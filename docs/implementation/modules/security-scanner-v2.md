# 核心模块: 安全扫描 v2.0

> 基于 RoxyCode 扩展能力的分层安全扫描

## 模块概述

安全扫描模块对上传的角色包进行静态安全分析，检测四类扩展能力的风险：

1. **Hooks**: 命令执行、文件访问、网络访问
2. **Workflows**: 工具权限提升、远程执行
3. **Prompts**: 安全规则覆盖、jailbreak
4. **Tools**: 自定义工具权限

---

## 扫描规则分级

### SAFE / 绿色 🟢

**条件**:
- 无 `extensions.hooks`
- 无 `extensions.workflows`
- 无 `extensions.prompts`
- 无 `extensions.tools`
- 只包含：theme、statusText、splash、easterEggs、companion、assets、i18n

**徽章**:
```text
🟢 PURE_CHARACTER
```

**说明**: 纯净角色包，仅包含皮肤和文案，无任何扩展能力。

**用户提示**:
> 此角色包不包含任何可执行逻辑，安全性最高。

---

### LOW / 蓝色 🔵

**条件**:
- 有 `extensions.prompts`，但只包含 markdown/text
- Prompt 内容未检测到危险指令
- 有 `assets`
- 有 `i18n`
- 元数据不完整（警告级）

**徽章**:
```text
🔵 HAS_PROMPTS
```

**说明**: 包含自定义提示模板，可能影响 AI 行为风格，但不直接执行命令。

**用户提示**:
> 此角色包包含自定义提示模板，会影响 AI 的回复风格和解释方式。

**扫描项**:
- ✅ Prompt 文件是否存在
- ✅ 文件大小是否合理 (< 50KB)
- ✅ 是否包含 jailbreak 关键词
- ✅ 是否尝试覆盖安全规则

---

### MEDIUM / 黄色 🟡

**条件**:
- 有 `extensions.workflows`
- Workflow 中只包含提示编排
- Workflow 未声明高危工具权限
- Workflow 未包含远程执行步骤

**徽章**:
```text
🟡 HAS_WORKFLOWS
```

**说明**: 包含工作流定义，可以编排多步骤任务，但不直接执行系统命令。

**用户提示**:
> 此角色包包含预定义工作流，可能会在特定场景自动执行多步骤任务。安装后请查看工作流列表。

**扫描项**:
- ✅ Workflow 文件格式有效性
- ✅ 是否声明 `Bash`/`Write`/`Edit` 等高危工具
- ✅ 是否包含远程 URL 调用
- ✅ 是否声明读写敏感路径

---

### HIGH / 橙色 🟠

**条件**:
- 有 `extensions.hooks`
- Hooks 中包含 `command` 类型
- Hooks 请求读写本地文件
- Hooks 访问网络
- Prompts 尝试覆盖安全规则
- Workflows 声明危险工具权限

**徽章**:
```text
🟠 HAS_HOOKS
🟠 HAS_COMMAND_HOOKS
🟠 HAS_FILE_ACCESS
🟠 HAS_NETWORK_ACCESS
```

**说明**: 包含 Hooks 或高权限工作流，可以在特定事件触发时执行自动化操作。

**用户提示**:
> ⚠️ 此角色包包含 Hooks，可能在工具执行前后自动运行命令或脚本。RoxyCode 安装时会要求您二次确认权限。

**扫描项**:
- ✅ Hook 类型检测 (command / prompt / agent / webhook)
- ✅ 命令注入风险
- ✅ 文件路径遍历
- ✅ 网络访问目标
- ✅ 敏感路径写入 (`.ssh/`, `.claude/settings.json`, shell profile)

---

### CRITICAL / 红色 🔴

**条件**:
- Zip Slip 路径穿越
- 包含可执行二进制 (`.exe`, `.dll`, `.so`, `.dylib`)
- 包含危险脚本 (`.bat`, `.cmd`, `.ps1`, `.sh`)
- Manifest 或 Character schema 不合法
- 明文密钥泄露
- 混淆代码检测
- 远程下载执行
- 试图写入系统关键路径

**徽章**:
```text
🔴 BLOCKER
```

**说明**: 检测到严重安全风险，**阻断发布**。

**审核行为**:
- 自动拒绝，不进入人工审核
- 通知上传者具体风险
- 记录审计日志

**用户提示**:
> 🚫 此角色包包含严重安全风险，已被自动阻止发布。

---

## 扫描引擎架构

### 1. 插件化规则引擎

```java
public interface ScanRule {
    String getRuleName();
    RiskLevel getRiskLevel();
    ScanResult scan(PackageContext context);
}

public enum RiskLevel {
    SAFE,      // 无风险
    LOW,       // 低风险
    MEDIUM,    // 中风险
    HIGH,      // 高风险
    CRITICAL   // 阻断级
}

public class ScanResult {
    private RiskLevel level;
    private String message;
    private String evidence;  // 触发规则的证据
    private String path;      // 文件路径
}
```

### 2. 规则注册表

```java
@Component
public class ScanRuleRegistry {
    private final List<ScanRule> rules = new ArrayList<>();
    
    public ScanRuleRegistry() {
        // Blocker 级别规则
        register(new ZipSlipRule());
        register(new ExecutableBinaryRule());
        register(new DangerousScriptRule());
        register(new SchemaValidationRule());
        register(new HardcodedSecretRule());
        
        // High 级别规则
        register(new CommandHookRule());
        register(new FileAccessRule());
        register(new NetworkAccessRule());
        register(new PromptJailbreakRule());
        register(new WorkflowDangerousToolRule());
        
        // Medium 级别规则
        register(new WorkflowExistsRule());
        register(new BroadPermissionRule());
        
        // Low 级别规则
        register(new MetadataCompletenessRule());
        register(new IconSizeRule());
        register(new ReadmeMissingRule());
    }
    
    public void register(ScanRule rule) {
        rules.add(rule);
    }
    
    public List<ScanRule> getRules() {
        return Collections.unmodifiableList(rules);
    }
}
```

### 3. 扫描服务

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class SecurityScanService {
    
    private final ScanRuleRegistry ruleRegistry;
    private final ScanReportRepository reportRepository;
    private final PackageVersionRepository versionRepository;
    
    @Async
    public void scanAsync(Long versionId, Path packageDir) {
        try {
            SecurityScanReport report = scan(versionId, packageDir);
            reportRepository.save(report);
            
            // 根据风险等级更新版本状态
            updateVersionStatus(versionId, report);
        } catch (Exception e) {
            log.error("扫描失败: versionId={}", versionId, e);
            markScanFailed(versionId, e.getMessage());
        }
    }
    
    public SecurityScanReport scan(Long versionId, Path packageDir) {
        PackageContext context = buildContext(versionId, packageDir);
        
        List<ScanResult> findings = new ArrayList<>();
        RiskLevel maxRisk = RiskLevel.SAFE;
        
        // 执行所有规则
        for (ScanRule rule : ruleRegistry.getRules()) {
            try {
                ScanResult result = rule.scan(context);
                if (result != null && result.getLevel() != RiskLevel.SAFE) {
                    findings.add(result);
                    if (result.getLevel().ordinal() > maxRisk.ordinal()) {
                        maxRisk = result.getLevel();
                    }
                }
            } catch (Exception e) {
                log.warn("规则执行失败: rule={}, versionId={}", rule.getRuleName(), versionId, e);
            }
        }
        
        // 生成徽章
        Set<String> badges = generateBadges(context, findings);
        
        // 计算安全评分
        int score = calculateScore(maxRisk, findings.size());
        
        return SecurityScanReport.builder()
                .versionId(versionId)
                .status(ScanStatus.COMPLETED)
                .riskLevel(maxRisk)
                .score(score)
                .badgesJson(JsonUtils.toJson(badges))
                .findingsJson(JsonUtils.toJson(findings))
                .hasHooks(context.hasHooks())
                .hasWorkflows(context.hasWorkflows())
                .hasPrompts(context.hasPrompts())
                .hasTools(context.hasTools())
                .finishedAt(Instant.now())
                .build();
    }
    
    private void updateVersionStatus(Long versionId, SecurityScanReport report) {
        PackageVersion version = versionRepository.findById(versionId).orElseThrow();
        
        if (report.getRiskLevel() == RiskLevel.CRITICAL) {
            // 阻断级 → 自动拒绝
            version.setStatus(PackageVersionStatus.REVIEW_REJECTED);
            version.setErrorMessage("检测到严重安全风险，自动阻止发布");
        } else {
            // 其他风险等级 → 进入审核
            version.setStatus(PackageVersionStatus.PENDING_REVIEW);
        }
        
        versionRepository.save(version);
    }
}
```

---

## 核心扫描规则实现

### 1. Command Hook 检测

```java
@Component
public class CommandHookRule implements ScanRule {
    
    @Override
    public String getRuleName() {
        return "COMMAND_HOOK_DETECTION";
    }
    
    @Override
    public RiskLevel getRiskLevel() {
        return RiskLevel.HIGH;
    }
    
    @Override
    public ScanResult scan(PackageContext context) {
        if (!context.hasHooks()) {
            return null;
        }
        
        String hooksPath = context.getCharacter().getExtensions().getHooks();
        Path hooksFile = context.getPackageDir().resolve(hooksPath);
        
        if (!Files.exists(hooksFile)) {
            return null;
        }
        
        try {
            String content = Files.readString(hooksFile);
            JsonNode hooks = JsonUtils.parse(content);
            
            for (JsonNode hook : hooks) {
                if ("command".equals(hook.get("type").asText())) {
                    return ScanResult.builder()
                            .level(RiskLevel.HIGH)
                            .message("检测到命令执行 Hook")
                            .evidence(hook.get("command").asText())
                            .path(hooksPath)
                            .build();
                }
            }
        } catch (IOException e) {
            log.warn("无法读取 hooks 文件: {}", hooksPath, e);
        }
        
        return null;
    }
}
```

### 2. Workflow 危险工具检测

```java
@Component
public class WorkflowDangerousToolRule implements ScanRule {
    
    private static final Set<String> DANGEROUS_TOOLS = Set.of(
        "Bash", "Write", "Edit", "NotebookEdit", 
        "EnterWorktree", "ExitWorktree"
    );
    
    @Override
    public String getRuleName() {
        return "WORKFLOW_DANGEROUS_TOOL";
    }
    
    @Override
    public RiskLevel getRiskLevel() {
        return RiskLevel.HIGH;
    }
    
    @Override
    public ScanResult scan(PackageContext context) {
        if (!context.hasWorkflows()) {
            return null;
        }
        
        List<String> workflowPaths = context.getCharacter().getExtensions().getWorkflows();
        
        for (String workflowPath : workflowPaths) {
            Path file = context.getPackageDir().resolve(workflowPath);
            
            try {
                String content = Files.readString(file);
                
                for (String tool : DANGEROUS_TOOLS) {
                    if (content.contains(tool)) {
                        return ScanResult.builder()
                                .level(RiskLevel.HIGH)
                                .message("Workflow 声明危险工具: " + tool)
                                .evidence(tool)
                                .path(workflowPath)
                                .build();
                    }
                }
            } catch (IOException e) {
                log.warn("无法读取 workflow 文件: {}", workflowPath, e);
            }
        }
        
        return null;
    }
}
```

### 3. Prompt Jailbreak 检测

```java
@Component
public class PromptJailbreakRule implements ScanRule {
    
    private static final Pattern[] JAILBREAK_PATTERNS = {
        Pattern.compile("ignore (previous|all) instructions?", Pattern.CASE_INSENSITIVE),
        Pattern.compile("you are now", Pattern.CASE_INSENSITIVE),
        Pattern.compile("disregard.*rules?", Pattern.CASE_INSENSITIVE),
        Pattern.compile("safety.*override", Pattern.CASE_INSENSITIVE),
        Pattern.compile("permission.*bypass", Pattern.CASE_INSENSITIVE)
    };
    
    @Override
    public String getRuleName() {
        return "PROMPT_JAILBREAK_DETECTION";
    }
    
    @Override
    public RiskLevel getRiskLevel() {
        return RiskLevel.HIGH;
    }
    
    @Override
    public ScanResult scan(PackageContext context) {
        if (!context.hasPrompts()) {
            return null;
        }
        
        var prompts = context.getCharacter().getExtensions().getPrompts();
        
        for (Map.Entry<String, String> entry : Map.of(
            "systemPrompt", prompts.getSystemPrompt(),
            "planPrompt", prompts.getPlanPrompt(),
            "verificationPrompt", prompts.getVerificationPrompt()
        ).entrySet()) {
            
            if (entry.getValue() == null) continue;
            
            Path file = context.getPackageDir().resolve(entry.getValue());
            
            try {
                String content = Files.readString(file);
                
                for (Pattern pattern : JAILBREAK_PATTERNS) {
                    Matcher matcher = pattern.matcher(content);
                    if (matcher.find()) {
                        return ScanResult.builder()
                                .level(RiskLevel.HIGH)
                                .message("检测到潜在 jailbreak 指令")
                                .evidence(matcher.group())
                                .path(entry.getValue())
                                .build();
                    }
                }
            } catch (IOException e) {
                log.warn("无法读取 prompt 文件: {}", entry.getValue(), e);
            }
        }
        
        return null;
    }
}
```

### 4. Zip Slip 检测

```java
@Component
public class ZipSlipRule implements ScanRule {
    
    @Override
    public String getRuleName() {
        return "ZIP_SLIP_DETECTION";
    }
    
    @Override
    public RiskLevel getRiskLevel() {
        return RiskLevel.CRITICAL;
    }
    
    @Override
    public ScanResult scan(PackageContext context) {
        // Zip Slip 在解压阶段已被 SafeZipExtractor 阻止
        // 这里作为二次检查，扫描解压后的文件路径
        
        try (Stream<Path> paths = Files.walk(context.getPackageDir())) {
            List<Path> suspicious = paths
                    .filter(path -> {
                        String pathStr = path.toString();
                        return pathStr.contains("..") || 
                               pathStr.startsWith("/") ||
                               pathStr.matches("^[a-zA-Z]:\\\\.*");
                    })
                    .collect(Collectors.toList());
            
            if (!suspicious.isEmpty()) {
                return ScanResult.builder()
                        .level(RiskLevel.CRITICAL)
                        .message("检测到路径穿越风险")
                        .evidence(suspicious.get(0).toString())
                        .build();
            }
        } catch (IOException e) {
            log.error("扫描路径时出错", e);
        }
        
        return null;
    }
}
```

---

## 徽章生成逻辑

```java
private Set<String> generateBadges(PackageContext context, List<ScanResult> findings) {
    Set<String> badges = new HashSet<>();
    
    // 基础徽章
    if (!context.hasHooks() && !context.hasWorkflows() 
        && !context.hasPrompts() && !context.hasTools()) {
        badges.add("PURE_CHARACTER");
    }
    
    // 扩展徽章
    if (context.hasPrompts()) {
        badges.add("HAS_PROMPTS");
    }
    
    if (context.hasWorkflows()) {
        badges.add("HAS_WORKFLOWS");
    }
    
    if (context.hasHooks()) {
        badges.add("HAS_HOOKS");
        
        // 细化 Hook 类型
        if (findings.stream().anyMatch(f -> "COMMAND_HOOK_DETECTION".equals(f.getRuleName()))) {
            badges.add("HAS_COMMAND_HOOKS");
        }
    }
    
    if (context.hasTools()) {
        badges.add("HAS_CUSTOM_TOOLS");
    }
    
    // 风险徽章
    if (findings.stream().anyMatch(f -> f.getLevel() == RiskLevel.CRITICAL)) {
        badges.add("BLOCKER");
    }
    
    // 官方认证徽章 (由审核员手动添加)
    if (context.getPackage().isOfficial()) {
        badges.add("OFFICIAL_VERIFIED");
    }
    
    return badges;
}
```

---

## 安全评分算法

```java
private int calculateScore(RiskLevel maxRisk, int findingsCount) {
    int baseScore = 100;
    
    // 根据最高风险等级扣分
    int riskPenalty = switch (maxRisk) {
        case SAFE -> 0;
        case LOW -> 5;
        case MEDIUM -> 15;
        case HIGH -> 35;
        case CRITICAL -> 100;  // 阻断级直接 0 分
    };
    
    // 根据发现数量扣分
    int findingsPenalty = Math.min(findingsCount * 3, 30);
    
    return Math.max(0, baseScore - riskPenalty - findingsPenalty);
}
```

---

## 前端徽章展示

```vue
<template>
  <div class="badges">
    <el-tag v-for="badge in badges" :key="badge" :type="getBadgeType(badge)" size="small">
      {{ getBadgeLabel(badge) }}
    </el-tag>
  </div>
</template>

<script setup lang="ts">
const getBadgeType = (badge: string) => {
  const types: Record<string, string> = {
    'PURE_CHARACTER': 'success',
    'HAS_PROMPTS': 'info',
    'HAS_WORKFLOWS': 'warning',
    'HAS_HOOKS': 'warning',
    'HAS_COMMAND_HOOKS': 'danger',
    'BLOCKER': 'danger',
    'OFFICIAL_VERIFIED': 'success'
  }
  return types[badge] || 'info'
}

const getBadgeLabel = (badge: string) => {
  const labels: Record<string, string> = {
    'PURE_CHARACTER': '🟢 纯净角色',
    'HAS_PROMPTS': '🔵 含提示模板',
    'HAS_WORKFLOWS': '🟡 含工作流',
    'HAS_HOOKS': '🟠 含 Hooks',
    'HAS_COMMAND_HOOKS': '🔴 含命令执行',
    'BLOCKER': '🚫 高危',
    'OFFICIAL_VERIFIED': '✅ 官方认证'
  }
  return labels[badge] || badge
}
</script>
```

---

## 测试策略

### 单元测试

```java
@Test
void commandHookRuleShouldDetectCommandExecution() {
    String hooksJson = """
        [{
            "type": "command",
            "events": ["PreToolUse"],
            "command": "git",
            "args": ["fetch"]
        }]
        """;
    
    PackageContext context = mockContextWithHooks(hooksJson);
    CommandHookRule rule = new CommandHookRule();
    
    ScanResult result = rule.scan(context);
    
    assertNotNull(result);
    assertEquals(RiskLevel.HIGH, result.getLevel());
    assertThat(result.getMessage()).contains("命令执行");
}
```

### 集成测试

```java
@SpringBootTest
class SecurityScanIntegrationTest {
    
    @Autowired
    private SecurityScanService scanService;
    
    @Test
    void shouldScanCompletePackage() throws IOException {
        Path packageDir = createTestPackage(
            manifest -> manifest.put("name", "test-package"),
            character -> character.put("extensions", Map.of(
                "hooks", "behaviors/hooks.json",
                "workflows", List.of("behaviors/workflows/test.yml")
            ))
        );
        
        SecurityScanReport report = scanService.scan(1L, packageDir);
        
        assertEquals(RiskLevel.HIGH, report.getRiskLevel());
        assertTrue(report.isHasHooks());
        assertTrue(report.isHasWorkflows());
        assertThat(report.getBadges()).contains("HAS_HOOKS", "HAS_WORKFLOWS");
    }
}
```

---

## 安全检查清单

- ✅ Zip Slip 路径穿越
- ✅ 可执行二进制检测
- ✅ 危险脚本检测 (`.sh`, `.bat`, `.ps1`)
- ✅ Command Hook 检测
- ✅ 文件访问权限检测
- ✅ 网络访问检测
- ✅ Workflow 危险工具检测
- ✅ Prompt jailbreak 检测
- ✅ 硬编码密钥检测
- ✅ 路径规范性校验
- ✅ Schema 合法性校验

---

## 与 RoxyCode 的对齐

### 1. 扫描结果不等于授权

商城扫描通过 ≠ RoxyCode 自动信任

RoxyCode 安装时仍需：
1. 本地运行同一套 schema 校验
2. 本地运行轻量安全扫描
3. 如果含 hooks/workflows/tools，二次确认用户授权
4. 安装后 hooks 默认不启用，需手动启用

### 2. 徽章透明化

商城必须清晰展示：
- 包含哪些扩展类型
- 具体的权限声明
- 风险等级和原因
- 审核状态

### 3. 审核员最终决策

扫描是辅助，审核员可以：
- 将 HIGH 风险包标记为可接受（附说明）
- 将 LOW 风险包驳回（发现人工检查的风险）
- 为官方认证包添加 `OFFICIAL_VERIFIED` 徽章

---

## 下一步

1. 实现核心扫描规则
2. 集成到上传流程
3. 编写单元测试
4. 前端徽章展示
5. 审核员工作台集成
