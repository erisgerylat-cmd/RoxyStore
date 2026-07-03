# RoxyCode 角色商城 - 开发计划 v2.0

> 基于新架构文档更新：database-design-v2、contract-alignment、cli-integration、upload-parser-v2

## 📋 文档版本

- **版本**: v2.0
- **更新日期**: 2026-07-03
- **主要变更**:
  - ✅ 数据库命名从 `role_package` 改为 `character_package`
  - ✅ 移除 `manifest.slug`，统一使用 `manifest.name`
  - ✅ 包-版本分离架构
  - ✅ 明确 RoxyCode 为契约事实源
  - ✅ CLI 集成 API 规范
  - ✅ 双重安全校验（商城 + CLI 本地）

---

## 🎯 核心变更说明

### 1. 命名统一

| 旧设计 | 新设计 | 原因 |
|--------|--------|------|
| `role_package` | `character_package` | 与 RoxyCode 代码库一致 |
| `manifest.slug` | `manifest.name` | RoxyCode schema 中无 slug |
| `rolepkg` 模块 | `character_package` 模块 | 避免与 RBAC 的 role 混淆 |

### 2. 数据库架构

**包与版本分离**:
```
character_packages (包级别)
  ├── name (全局唯一, = manifest.name)
  ├── owner_id
  ├── total_downloads
  └── latest_version_id
      ↓
character_package_versions (版本级别)
  ├── package_id
  ├── version
  ├── manifest_json (完整快照)
  ├── character_json (完整快照)
  ├── status (状态机)
  └── file_sha256
```

### 3. 契约对齐

**RoxyCode 是事实源**:
```
RoxyCode (事实源)
  ├── CharacterSchema.ts
  ├── ManifestSchema.ts
  └── CHARACTER_PACKAGE_SPEC.md
      ↓
RoxyStore (消费者)
  ├── contracts/schemas/*.schema.json (从 RoxyCode 生成)
  ├── 后端: JSON Schema 校验
  └── 前端: TypeScript 类型生成
```

### 4. 双重校验

```
商城上传校验:
  ↓
ManifestSchema + CharacterSchema
  ↓
路径安全 + 扩展名白名单
  ↓
生成预览模型 + 安全扫描
  ↓
发布到商城
  ↓
CLI 下载后:
  ↓
SHA-256 校验 (强制)
  ↓
本地再次 schema 校验
  ↓
本地路径安全扫描
  ↓
风险二次确认
  ↓
安装到本地
```

---

## 📅 更新后的实施路线图

### 阶段 0: 项目初始化 (3-5 天)

**无变更**，保持原计划。

**验收标准**:
- ✓ 后端启动成功
- ✓ 前端启动成功
- ✓ Docker 基础设施运行

---

### 阶段 1: 契约与数据库 (4-5 天) ⚠️ 已更新

**目标**: 建立契约对齐机制和新数据库结构

**任务**:
- [ ] 从 RoxyCode 生成 JSON Schema
  - `manifest.v1.schema.json`
  - `character.v1.schema.json`
  - `scan-report.v1.schema.json`
  - `preview-model.v1.schema.json`
- [ ] 创建示例角色包
  - `roxy-sensei.roxychar`
  - 用于契约测试
- [ ] 创建 Flyway 迁移脚本
  - `V1__init_character_packages.sql`
  - 使用 `character_packages` / `character_package_versions`
  - 包-版本分离架构
- [ ] 后端加载 JSON Schema validator
  - ManifestSchema
  - CharacterSchema
- [ ] 前端生成 TypeScript 类型
  - `npm run generate-types`
- [ ] 契约测试框架
  - 验证 RoxyStore schema 与 RoxyCode schema 一致

**新增文件**:
```
contracts/
├── schemas/
│   ├── manifest.v1.schema.json      ← 从 RoxyCode 生成
│   ├── character.v1.schema.json     ← 从 RoxyCode 生成
│   ├── scan-report.v1.schema.json
│   └── preview-model.v1.schema.json
├── examples/
│   └── roxy-sensei-manifest.json
└── README.md                         ← 契约管理说明
```

**数据库迁移**:
```sql
-- V1__init_character_packages.sql
CREATE TABLE character_packages (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL UNIQUE,  -- manifest.name
    display_name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    author_name VARCHAR(100),
    owner_id BIGINT NOT NULL,
    latest_version_id BIGINT NULL,
    total_downloads BIGINT DEFAULT 0,
    -- ...
);

CREATE TABLE character_package_versions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    package_id BIGINT NOT NULL,
    version VARCHAR(50) NOT NULL,
    manifest_json JSON NOT NULL,
    character_json JSON NOT NULL,
    status ENUM('UPLOADED', 'PARSING', ...) DEFAULT 'UPLOADED',
    file_sha256 CHAR(64) NOT NULL UNIQUE,
    -- ...
    UNIQUE KEY uk_package_version (package_id, version)
);
```

**验收标准**:
- ✓ JSON Schema 可从 RoxyCode 生成
- ✓ 示例包通过 schema 校验
- ✓ 数据库迁移成功
- ✓ 前端类型生成成功
- ✓ 契约测试通过

---

### 阶段 2: 认证鉴权 (4-5 天)

**无重大变更**，保持原计划。

**注意**: 用户表保持 `users`，无需改名。

---

### 阶段 3: 角色包上传解析 (6-8 天) ⚠️ 已更新

**目标**: 实现与 RoxyCode 完全对齐的上传解析流程

**关键变更**:
1. **移除 slug**: 使用 `manifest.name` 作为唯一包名
2. **同时校验 manifest + character**: 不只校验 manifest
3. **character 入口定位**: `manifest.contributes.character ?? manifest.main ?? "character.json"`
4. **路径安全**: 与 RoxyCode `CustomCharacterLoader` 一致的规则
5. **扩展检测**: 提取 hooks/workflows/prompts/tools 摘要
6. **预览模型生成**: 提前生成安全的预览数据

**核心代码结构**:
```java
CharacterPackageUploadController  // 控制器
    ↓
CharacterPackageUploadService     // 编排服务
    ↓
CharacterPackageParser            // 解析核心
    ├── SafeZipExtractor          // Zip 安全解压
    ├── ManifestValidator         // manifest schema 校验
    ├── CharacterValidator        // character schema 校验
    ├── PackagePathValidator      // 路径安全校验
    └── PreviewModelBuilder       // 预览模型生成
```

**解析流程**:
```
用户上传 .roxychar
    ↓
1. 前端基础校验 (扩展名、大小)
    ↓
2. 后端接收 + SHA-256
    ↓
3. 创建 version 记录 (状态: UPLOADED)
    ↓
4. 安全解压到临时目录
   - Zip Slip 防护
   - 文件数量限制 (≤500)
   - 总大小限制 (≤50MB)
   - 危险扩展名阻断
    ↓
5. 定位包根目录
   - manifest.json 在根目录
   - 或唯一顶层目录内
    ↓
6. 读取并校验 manifest.json
   - ManifestSchema.parse()
   - name kebab-case
   - version SemVer
    ↓
7. 定位 character.json
   - manifest.contributes.character
   - fallback manifest.main
   - fallback "character.json"
    ↓
8. 读取并校验 character.json
   - CharacterSchema.parse()
   - character.id kebab-case
    ↓
9. 校验所有引用路径
   - assets (icon, avatar, sprites)
   - extensions (hooks, workflows, prompts, tools)
   - i18n 文件
   - 所有路径禁止: 绝对路径、..、URL、盘符
    ↓
10. 生成解析结果
    - manifest
    - character
    - behaviorProfile (提取 behavior)
    - previewModel (安全预览数据)
    - extensionSummary (has*)
    - fileManifest
    ↓
11. 创建/更新 character_packages
    - name = manifest.name
    - display_name = manifest.displayName
    - 映射 author/repository/license/keywords
    ↓
12. 更新 character_package_versions
    - package_id
    - version = manifest.version
    - manifest_json (完整快照)
    - character_json (完整快照)
    - status = SCANNING
    ↓
13. 生成文件清单 (character_package_files)
    ↓
14. 上传到 MinIO private bucket
    ↓
15. 触发安全扫描
    ↓
16. 清理临时文件
```

**路径安全规则**:
```java
// 与 RoxyCode 一致
public Path resolvePackagePath(Path baseDir, String packagePath) {
    // 1. 禁止 URL
    if (packagePath.matches("(?i)^https?://.*")) {
        throw new SecurityException();
    }
    
    // 2. 禁止绝对路径
    if (packagePath.startsWith("/") || packagePath.startsWith("\\\\")) {
        throw new SecurityException();
    }
    
    // 3. 禁止 Windows 盘符
    if (packagePath.matches("^[a-zA-Z]:[\\\\/].*")) {
        throw new SecurityException();
    }
    
    // 4. 禁止 .. 段
    for (String segment : packagePath.split("[\\\\/]+")) {
        if ("..".equals(segment)) {
            throw new SecurityException();
        }
    }
    
    // 5. 解析后必须仍在 baseDir 内
    Path resolved = baseDir.resolve(packagePath).normalize();
    if (!resolved.startsWith(baseDir.normalize())) {
        throw new SecurityException();
    }
    
    return resolved;
}
```

**验收标准**:
- ✓ 合法包可上传
- ✓ 使用 `manifest.name` 而非 `slug`
- ✓ 同时校验 manifest + character
- ✓ character 入口定位正确
- ✓ 路径安全规则与 RoxyCode 一致
- ✓ Zip Slip 被阻断
- ✓ 危险文件被阻断
- ✓ 引用路径校验生效
- ✓ 生成预览模型
- ✓ 生成扩展摘要
- ✓ manifest/character 完整快照存储

**详细文档**: [upload-parser-v2.md](docs/implementation/modules/upload-parser-v2.md)

---

### 阶段 4: 安全扫描 (4-6 天) ⚠️ 已更新

**目标**: 扫描 hooks/workflows/prompts/tools 风险

**关键变更**:
1. **扩展字段检测**:
   - `has_hooks`
   - `has_workflows`
   - `has_prompts`
   - `has_tools`
2. **徽章系统**:
   - `PURE_CHARACTER` (无任何扩展)
   - `HAS_WORKFLOWS`
   - `HAS_HOOKS`
   - `HAS_PROMPTS`
   - `HAS_TOOLS`
   - `OFFICIAL_VERIFIED`
3. **risk_level**:
   - `SAFE`: 纯角色
   - `LOW`: 有 prompts
   - `MEDIUM`: 有 workflows
   - `HIGH`: 有 hooks
   - `CRITICAL`: 有危险 hooks 或工具

**扫描规则**:
```java
SecurityScanner
    ├── PathSafetyRule         // 已在解析阶段完成
    ├── ExtensionNameRule      // 已在解析阶段完成
    ├── ExecutableFileRule     // 可执行文件
    ├── HooksAnalysisRule      // 分析 hooks 内容
    ├── WorkflowAnalysisRule   // 分析 workflow YAML
    ├── PromptAnalysisRule     // 分析 prompt 内容
    ├── ToolAnalysisRule       // 分析自定义工具
    └── SecretPatternRule      // 密钥泄露检测
```

**验收标准**:
- ✓ 扫描报告生成
- ✓ 扩展字段正确标记
- ✓ 安全徽章正确
- ✓ 高危包被阻断或警告

---

### 阶段 5: 审核工作台 (5-7 天)

**无重大变更**，保持原计划。

---

### 阶段 6: 发布与下载 (5-6 天) ⚠️ 已更新

**目标**: CLI 集成 API + 预签名下载

**新增 API**:

```
GET  /api/packages?q=&style=&risk=&sort=
GET  /api/packages/{name}
GET  /api/packages/{name}/versions
POST /api/packages/{name}/versions/{version}/download
POST /api/packages/{name}/versions/{version}/download-complete
```

**下载响应**:
```json
{
  "downloadUrl": "https://cdn.roxystore.dev/...",
  "expiresAt": "2026-07-03T12:05:00Z",
  "sha256": "a3b5c8d9...",
  "size": 1024000,
  "manifest": { ... },
  "risk": {
    "level": "SAFE",
    "badges": ["PURE_CHARACTER"],
    "hasHooks": false,
    "hasWorkflows": false,
    "hasPrompts": false,
    "hasTools": false,
    "warnings": []
  }
}
```

**关键设计**:
1. **预签名 URL**: 5 分钟有效期
2. **SHA-256 强制返回**: CLI 必须校验
3. **风险摘要**: CLI 展示给用户
4. **manifest 快照**: CLI 可提前检查兼容性

**CLI 安装流程**:
```
/character install roxy-sensei
    ↓
1. GET /api/packages/roxy-sensei
    ↓
2. 检查 manifest.engines.roxycode 兼容性
    ↓
3. POST /api/packages/roxy-sensei/versions/1.2.0/download
    ↓
4. 展示风险摘要，要求用户确认 (如有 hooks)
    ↓
5. 下载 .roxychar
    ↓
6. 计算 SHA-256，与商城返回值比对
    ↓
7. 本地再次运行安全扫描
    ↓
8. CharacterPackageManager.installPackage()
    ↓
9. POST .../download-complete (可选)
```

**验收标准**:
- ✓ 搜索 API 支持行为画像筛选
- ✓ 下载 API 返回 SHA-256
- ✓ 预签名 URL 生效
- ✓ URL 过期后失效
- ✓ 下载事件记录

**详细文档**: [cli-integration.md](docs/architecture/cli-integration.md)

---

### 阶段 7: 行为画像 (3-4 天)

**无重大变更**，保持原计划。

**注意**: 行为画像提取从 `character.behavior` 字段。

---

### 阶段 8: 实时预览 (3-4 天)

**无重大变更**，保持原计划。

**注意**: 使用解析阶段生成的 `PreviewModel`，不直接渲染完整 `character.json`。

---

### 阶段 9: 测试与加固 (6-8 天) ⚠️ 已更新

**新增测试**:

#### 契约测试
```java
@Test
void manifestSchemaShouldMatchRoxyCode() {
    JsonSchema roxyStoreSchema = loadSchema("manifest.v1.schema.json");
    JsonSchema roxyCodeSchema = loadSchemaFromUrl(
        "https://roxycode.dev/schemas/manifest.v1.json"
    );
    
    assertEquals(
        roxyCodeSchema.getRequiredFields(),
        roxyStoreSchema.getRequiredFields()
    );
}
```

#### 路径安全测试
```java
@ParameterizedTest
@ValueSource(strings = {
    "../etc/passwd",
    "/etc/passwd",
    "C:\\Windows\\system32",
    "http://evil.com/payload"
})
void shouldRejectSamePathsAsRoxyCode(String path) {
    assertThrows(SecurityException.class, () -> {
        validatePackagePath(baseDir, path);
    });
}
```

#### CLI 集成测试
```bash
# 端到端测试
/character install test-package
# 验证本地 SHA-256 校验
# 验证本地再次安全扫描
# 验证安装成功
```

**验收标准**:
- ✓ 契约测试通过
- ✓ 路径安全与 RoxyCode 一致
- ✓ CLI 安装流程完整
- ✓ SHA-256 不匹配被拒绝
- ✓ 风险二次确认生效

---

### 阶段 10: 部署 (2-3 天)

**无重大变更**，保持原计划。

---

## 🔄 迁移指南 (如果已有旧代码)

### 数据库迁移

```sql
-- 1. 重命名表
RENAME TABLE role_packages TO character_packages;
RENAME TABLE role_package_versions TO character_package_versions;
RENAME TABLE role_package_files TO character_package_files;

-- 2. 移除 slug 字段 (如果存在)
ALTER TABLE character_packages DROP COLUMN slug;

-- 3. 确保 name 是唯一索引
ALTER TABLE character_packages 
ADD UNIQUE INDEX uk_name (name);

-- 4. 添加新字段
ALTER TABLE character_packages
ADD COLUMN author_name VARCHAR(100) NOT NULL AFTER description,
ADD COLUMN author_email VARCHAR(255) AFTER author_name,
ADD COLUMN repository_type VARCHAR(20) AFTER author_url;
```

### 代码迁移

```java
// 旧代码
String slug = manifest.getSlug();
packageRepository.findBySlug(slug);

// 新代码
String name = manifest.getName();
packageRepository.findByName(name);
```

```java
// 旧代码
@Table(name = "role_packages")
public class RolePackage { ... }

// 新代码
@Table(name = "character_packages")
public class CharacterPackage { ... }
```

---

## 📚 更新后的文档结构

```
docs/
├── architecture/
│   ├── database-design-v2.md          ← 新数据库设计
│   ├── contract-alignment.md          ← 契约对齐策略
│   ├── cli-integration.md             ← CLI 集成规范
│   └── database-design.md             (已废弃)
├── implementation/
│   ├── 00-overview.md                 ← 需更新
│   ├── 01-phase0-initialization.md
│   └── modules/
│       ├── upload-parser-v2.md        ← 新上传解析
│       ├── security-scanner-v2.md     ← 新安全扫描
│       └── ...
└── contracts/
    ├── README.md                       ← 契约管理说明
    ├── schemas/
    │   ├── manifest.v1.schema.json
    │   ├── character.v1.schema.json
    │   ├── scan-report.v1.schema.json
    │   └── preview-model.v1.schema.json
    └── examples/
        └── roxy-sensei-manifest.json
```

---

## ⚠️ 重要注意事项

### 1. RoxyCode 是事实源

**所有 schema 定义必须从 RoxyCode 生成或同步**。

禁止：
- ❌ RoxyStore 独立定义 schema
- ❌ RoxyStore 要求 RoxyCode 适配

正确：
- ✅ 从 RoxyCode 生成 JSON Schema
- ✅ CI 检查 schema 一致性
- ✅ 契约测试确保对齐

### 2. 双重校验

商城扫描通过 ≠ CLI 直接信任。

CLI 必须：
- ✅ SHA-256 强制校验
- ✅ 本地再次 schema 校验
- ✅ 本地路径安全扫描
- ✅ 风险二次确认

### 3. 命名统一

| 禁止使用 | 正确使用 |
|---------|---------|
| ❌ role_package | ✅ character_package |
| ❌ slug | ✅ name (= manifest.name) |
| ❌ rolepkg | ✅ character package / character_package |

### 4. manifest.name 作为唯一包名

```java
// 正确
String packageName = manifest.getName();
CharacterPackage pkg = packageRepository.findByName(packageName);

// 错误
String slug = manifest.getSlug();  // manifest 中无此字段
```

### 5. 包-版本分离

收藏、评分、所有权挂在包上，不挂在版本上。

```java
// 正确
favorites.add(package.getId(), user.getId());

// 错误
favorites.add(version.getId(), user.getId());
```

---

## 📊 更新后的时间估算

| 阶段 | 原估算 | 新估算 | 变化原因 |
|------|--------|--------|----------|
| 阶段 0 | 3-5 天 | 3-5 天 | 无变化 |
| 阶段 1 | 3-4 天 | 4-5 天 | +契约生成流程 |
| 阶段 2 | 4-5 天 | 4-5 天 | 无变化 |
| 阶段 3 | 5-7 天 | 6-8 天 | +character 校验 +路径校验 |
| 阶段 4 | 4-6 天 | 4-6 天 | 无变化 |
| 阶段 5 | 5-7 天 | 5-7 天 | 无变化 |
| 阶段 6 | 4-5 天 | 5-6 天 | +CLI 集成 API |
| 阶段 7 | 3-4 天 | 3-4 天 | 无变化 |
| 阶段 8 | 3-4 天 | 3-4 天 | 无变化 |
| 阶段 9 | 5-7 天 | 6-8 天 | +契约测试 |
| 阶段 10 | 2-3 天 | 2-3 天 | 无变化 |
| **总计** | **41-57 天** | **45-61 天** | **+4-4 天** |

---

## ✅ 验收清单 v2.0

### 契约对齐
- [ ] JSON Schema 从 RoxyCode 生成
- [ ] 契约测试通过
- [ ] 示例包在 RoxyCode 和 RoxyStore 均可解析

### 数据库
- [ ] 使用 `character_packages` / `character_package_versions`
- [ ] 包-版本分离
- [ ] `name` 字段唯一索引
- [ ] 无 `slug` 字段

### 上传解析
- [ ] 使用 `manifest.name` 作为包名
- [ ] 同时校验 manifest + character
- [ ] character 入口定位正确
- [ ] 路径安全与 RoxyCode 一致
- [ ] 生成预览模型和扩展摘要

### CLI 集成
- [ ] 下载 API 返回 SHA-256
- [ ] 预签名 URL 5 分钟有效
- [ ] CLI 本地再次校验
- [ ] 风险二次确认

---

## 📖 下一步行动

1. ✅ 阅读新架构文档
2. ⬜ 从 RoxyCode 生成 JSON Schema
3. ⬜ 执行数据库迁移 (如果已有旧数据)
4. ⬜ 更新后端代码:
   - `RolePackage` → `CharacterPackage`
   - 移除 `slug` 引用
   - 添加 character 校验
5. ⬜ 实现 CLI 集成 API
6. ⬜ 运行契约测试

---

## 🔗 相关文档

- [数据库设计 v2.0](docs/architecture/database-design-v2.md)
- [契约对齐策略](docs/architecture/contract-alignment.md)
- [CLI 集成规范](docs/architecture/cli-integration.md)
- [上传解析 v2.0](docs/implementation/modules/upload-parser-v2.md)
- [安全扫描 v2.0](docs/implementation/modules/security-scanner-v2.md)

---

**最后更新**: 2026-07-03  
**负责人**: 开发团队  
**审核**: 架构团队
