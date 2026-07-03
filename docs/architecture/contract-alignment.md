# RoxyCode 契约对齐文档

> RoxyStore 与 RoxyCode CLI 的契约管理策略

## 核心原则

### 1. RoxyCode 是事实源

RoxyCode CLI 是角色包的**消费者和运行时**，它的 schema 定义是事实源：

```text
RoxyCode (事实源)
  ├── src/aesthetic/character/CharacterSchema.ts
  ├── src/aesthetic/character/types.ts
  └── docs/CHARACTER_PACKAGE_SPEC.md
      ↓
RoxyStore (消费者)
  ├── contracts/schemas/*.schema.json
  ├── backend: JSON Schema 校验
  └── frontend: TypeScript 类型生成
```

**不允许 RoxyStore 独立定义 schema 后要求 RoxyCode 适配。**

---

## 契约管理策略

### 方案 A: 共享契约包 (推荐)

创建独立的契约包，双方引用：

```text
@roxycode/character-contracts/
├── schemas/
│   ├── manifest.v1.schema.json
│   ├── character.v1.schema.json
│   ├── scan-report.v1.schema.json
│   └── preview-model.v1.schema.json
├── src/
│   ├── zod.ts                      # Zod schema (RoxyCode 用)
│   ├── json-schema.ts              # JSON Schema (RoxyStore 用)
│   └── types.ts                    # TypeScript 类型
├── package.json
└── README.md
```

#### 消费方式

| 消费方 | 用法 |
|---|---|
| RoxyCode CLI | `import { CharacterSchema } from '@roxycode/character-contracts'` |
| RoxyStore 后端 | 复制 `schemas/*.json` 到 `src/main/resources/schemas/` |
| RoxyStore 前端 | `npm install @roxycode/character-contracts` |
| CI 契约测试 | 自动验证 schema 一致性 |

#### 优势

- ✅ 单一事实源
- ✅ 类型安全
- ✅ 版本管理清晰
- ✅ 支持 schema 演进

---

### 方案 B: 从 RoxyCode 生成 (MVP 可用)

短期如果不拆包，从 RoxyCode Zod schema 生成 JSON Schema：

```bash
# 在 RoxyCode 仓库
cd src/aesthetic/character
npx zod-to-json-schema CharacterSchema.ts > character.v1.schema.json

# 复制到 RoxyStore
cp character.v1.schema.json ~/RoxyStore/contracts/schemas/
```

#### CI 检查

```yaml
# .github/workflows/contract-sync.yml
name: Contract Sync Check

on:
  push:
    paths:
      - 'src/aesthetic/character/CharacterSchema.ts'

jobs:
  check:
    runs-on: ubuntu-latest
    steps:
      - name: Generate JSON Schema
        run: npx zod-to-json-schema src/aesthetic/character/CharacterSchema.ts
      
      - name: Compare with RoxyStore
        run: |
          diff generated.json ~/RoxyStore/contracts/schemas/character.v1.schema.json
          if [ $? -ne 0 ]; then
            echo "❌ Schema drift detected!"
            exit 1
          fi
```

---

## 核心契约定义

### 1. Manifest Schema

**事实源**: RoxyCode `ManifestSchema`

**关键字段**:

```json
{
  "$schema": "https://roxycode.dev/schemas/manifest.v1.json",
  "name": "string (kebab-case, 全局唯一)",
  "version": "string (SemVer)",
  "displayName": "string",
  "description": "string (10-500 chars)",
  "author": {
    "name": "string",
    "email": "string (optional)",
    "url": "string (optional)"
  },
  "license": "string (optional)",
  "repository": {
    "type": "string",
    "url": "string"
  },
  "keywords": ["string[]"],
  "categories": ["string[]"],
  "engines": {
    "roxycode": "string (semver range)"
  },
  "main": "string (default: character.json)",
  "contributes": {
    "character": "string (optional, 优先级高于 main)",
    "workflows": ["string[]"],
    "hooks": "string",
    "themes": ["string[]"]
  },
  "metadata": {
    "source": "string (optional)",
    "characterType": "string (optional)",
    "tags": ["string[]"],
    "ageRating": "everyone | 13+ | 16+ | 18+",
    "preview": "string (url, optional)"
  }
}
```

**RoxyStore 映射规则**:

| RoxyStore 数据库字段 | Manifest 来源 |
|---|---|
| `character_packages.name` | `manifest.name` |
| `character_packages.display_name` | `manifest.displayName` |
| `character_packages.description` | `manifest.description` |
| `character_packages.author_name` | `manifest.author.name` |
| `character_packages.author_email` | `manifest.author.email` |
| `character_packages.author_url` | `manifest.author.url` |
| `character_packages.repository_type` | `manifest.repository.type` |
| `character_packages.repository_url` | `manifest.repository.url` |
| `character_packages.license` | `manifest.license` |
| `character_packages.keywords_json` | `manifest.keywords` |
| `character_packages.categories_json` | `manifest.categories` |
| `character_packages.character_type` | `manifest.metadata.characterType` |
| `character_packages.age_rating` | `manifest.metadata.ageRating` |
| `character_packages.tags_json` | `manifest.metadata.tags` |
| `character_package_versions.version` | `manifest.version` |
| `character_package_versions.manifest_json` | 完整 `manifest.json` 快照 |

---

### 2. Character Schema

**事实源**: RoxyCode `CharacterSchema`

**关键字段**:

```json
{
  "id": "string (kebab-case)",
  "name": "string",
  "nameEn": "string",
  "title": "string",
  "description": "string",
  "personality": "string",
  "theme": {
    "primary": "#RRGGBB",
    "secondary": "#RRGGBB",
    "accent": "#RRGGBB",
    "dim": "#RRGGBB",
    "error": "#RRGGBB",
    "success": "#RRGGBB",
    "tagline": "#RRGGBB"
  },
  "behavior": {
    "explanationStyle": "concise | structured | teaching | deep | playful",
    "reviewFocus": ["correctness", "security", "performance", ...],
    "riskPreference": "conservative | balanced | bold",
    "preferredMode": "lite | economic | standard | ultimate",
    "workflowBias": ["string[]"],
    "responseRules": ["string[]"]
  },
  "statusText": { ... },
  "splash": { ... },
  "easterEggs": { ... },
  "errorMessages": { ... },
  "systemPromptPersona": "string",
  "companion": { ... },
  "assets": {
    "icon": "string (相对路径)",
    "avatar": "string",
    "splashArt": ["string[]"],
    "sprites": { ... }
  },
  "extensions": {
    "hooks": "string (相对路径)",
    "workflows": ["string[]"],
    "prompts": {
      "systemPrompt": "string",
      "planPrompt": "string",
      "verificationPrompt": "string"
    },
    "tools": ["string[]"]
  },
  "i18n": {
    "zh-CN": { ... },
    "en-US": { ... }
  },
  "metadata": {
    "source": "string",
    "characterType": "string",
    "tags": ["string[]"],
    "ageRating": "everyone | 13+ | 16+ | 18+"
  }
}
```

**RoxyStore 使用规则**:

- 完整存储到 `character_package_versions.character_json`
- 提取 `behavior` 用于行为画像推荐
- 提取 `theme`、`splash`、`companion` 用于预览生成
- 扫描 `extensions` 用于安全风险评估

---

### 3. 包解析顺序

RoxyStore 必须复刻 RoxyCode 的加载逻辑：

```text
1. 读取并校验 manifest.json
2. characterEntry = manifest.contributes.character 
                    ?? manifest.main 
                    ?? "character.json"
3. 校验 characterEntry 路径安全性
4. 读取并校验 character.json
5. 校验所有 assets/extensions/i18n 引用的本地路径：
   - 必须是相对路径
   - 禁止绝对路径
   - 禁止 Windows 盘符路径
   - 禁止包含 ..
   - 禁止 http:// / https:// 作为本地资源
   - 解析后必须仍在包根目录内
6. 提取行为画像和预览模型
7. 生成文件清单
8. 触发安全扫描
```

---

### 4. 路径安全规则

与 RoxyCode `CustomCharacterLoader` 保持一致：

```typescript
// RoxyCode 当前规则
function validatePackagePath(packagePath: string): void {
  // 1. 拒绝绝对路径
  if (isAbsolute(packagePath) || /^[a-zA-Z]:[\\/]/.test(packagePath)) {
    throw new Error('Path must be relative');
  }
  
  // 2. 拒绝 URL
  if (/^https?:\/\//i.test(packagePath)) {
    throw new Error('Path must be local');
  }
  
  // 3. 拒绝 ..
  if (packagePath.split(/[\\/]+/).includes('..')) {
    throw new Error('Path must not contain ..');
  }
  
  // 4. 解析后校验仍在包根内
  const resolved = resolve(baseDir, packagePath);
  const normalizedBase = resolve(baseDir);
  const relativePath = relative(normalizedBase, resolved);
  
  if (relativePath === '..' || relativePath.startsWith(`..${sep}`) || isAbsolute(relativePath)) {
    throw new Error('Path escapes package root');
  }
}
```

**RoxyStore 后端必须实现相同逻辑。**

---

## 扩展字段处理

### 1. extensions.hooks

**扫描规则**:

- 读取 hooks 文件内容
- 检测是否包含 `command` 类型 hook
- 检测是否访问网络
- 检测是否写入敏感路径

**商城行为**:

- 含 `command` hook → 高风险，徽章标记
- 不执行任何 hook
- 透明展示 hook 声明

---

### 2. extensions.workflows

**扫描规则**:

- 解析 workflow YAML
- 检测是否声明危险工具权限
- 检测是否包含远程执行步骤

**商城行为**:

- 含 workflow → 中风险
- 不执行 workflow
- 预览时可展示 workflow 列表

---

### 3. extensions.prompts

**扫描规则**:

- 读取 prompt 文件内容
- 检测是否尝试覆盖安全规则
- 检测是否包含 jailbreak 指令

**商城行为**:

- 含 prompt → 低风险
- 可在预览中展示 prompt 片段（前 200 字符）

---

### 4. extensions.tools

**扫描规则**:

- 检测工具类型
- 检测权限声明

**商城行为**:

- 含自定义工具 → 高风险
- MVP 可能不支持

---

## Schema 演进策略

### 版本化

```text
manifest.v1.schema.json  ← 当前稳定版
manifest.v2.schema.json  ← 下一代草案
```

### 向后兼容规则

1. **新增字段**: 必须是 optional
2. **废弃字段**: 保留但标记 deprecated
3. **重大变更**: 新增版本号

### 升级路径

```text
用户上传 v1 包 → 商城自动转换为 v2 内部格式
RoxyCode 仍可安装 v1 和 v2 包
```

---

## 契约测试策略

### 1. Schema 一致性测试

```java
@Test
void manifestSchemaShouldMatchRoxyCodeDefinition() {
    // 加载 RoxyStore 的 schema
    JsonSchema roxyStoreSchema = loadSchema("manifest.v1.schema.json");
    
    // 加载 RoxyCode 生成的 schema
    JsonSchema roxyCodeSchema = loadSchemaFromUrl("https://roxycode.dev/schemas/manifest.v1.json");
    
    // 对比关键字段
    assertEquals(roxyCodeSchema.getRequiredFields(), roxyStoreSchema.getRequiredFields());
}
```

### 2. 示例包测试

```java
@Test
void shouldAcceptValidRoxyCodePackage() {
    // 使用 RoxyCode 实际生成的包
    Path packagePath = Paths.get("test-fixtures/roxy-sensei.roxychar");
    
    // RoxyStore 应该能解析
    ParsedPackage parsed = parseService.parse(packagePath);
    assertNotNull(parsed.getManifest());
}
```

### 3. 路径安全测试

```java
@Test
void shouldRejectSamePathAttacksAsRoxyCode() {
    String[] maliciousPaths = {
        "../etc/passwd",
        "/etc/passwd",
        "C:\\Windows\\system32",
        "http://evil.com/script.sh",
        "assets/../../secret.key"
    };
    
    for (String path : maliciousPaths) {
        assertThrows(SecurityException.class, () -> {
            validatePackagePath(baseDir, path);
        });
    }
}
```

---

## CI/CD 集成

### GitHub Actions 示例

```yaml
name: Contract Alignment Check

on:
  push:
    paths:
      - 'contracts/schemas/**'
  pull_request:

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout RoxyStore
        uses: actions/checkout@v3
      
      - name: Checkout RoxyCode
        uses: actions/checkout@v3
        with:
          repository: roxycode/roxycode
          path: roxycode
      
      - name: Generate RoxyCode Schema
        run: |
          cd roxycode
          npm install
          npx zod-to-json-schema src/aesthetic/character/CharacterSchema.ts \
            > /tmp/roxycode-character.schema.json
      
      - name: Compare Schemas
        run: |
          diff /tmp/roxycode-character.schema.json \
               contracts/schemas/character.v1.schema.json
          
          if [ $? -ne 0 ]; then
            echo "❌ Schema drift detected!"
            echo "Please sync contracts/schemas/ with RoxyCode"
            exit 1
          fi
          
          echo "✅ Schemas are aligned"
      
      - name: Run Contract Tests
        run: |
          mvn test -Dtest=ContractAlignmentTest
```

---

## 命名规范对齐

### 1. 包名称

| RoxyCode | RoxyStore |
|---|---|
| Character | Character (✅) |
| CharacterPackage | CharacterPackage (✅) |
| `.roxychar` | `.roxychar` (✅) |
| `character.json` | `character.json` (✅) |
| `manifest.json` | `manifest.json` (✅) |

**禁止使用**:

- ❌ Role Package
- ❌ Plugin Package
- ❌ Extension Package

---

### 2. 数据库命名

| 表名 | 字段命名风格 |
|---|---|
| `character_packages` | snake_case |
| `character_package_versions` | snake_case |

**禁止使用**:

- ❌ `role_packages`
- ❌ `rolePackages` (驼峰不适合 SQL)

---

### 3. API 端点

```text
GET  /api/packages
GET  /api/packages/{name}
GET  /api/packages/{name}/versions
POST /api/packages/{name}/versions/{version}/download
```

**禁止使用**:

- ❌ `/api/roles`
- ❌ `/api/plugins`

---

## 下一步行动

1. ✅ 明确 RoxyCode 为事实源
2. ⬜ 从 RoxyCode 生成 JSON Schema
3. ⬜ 编写契约测试
4. ⬜ 配置 CI 检查
5. ⬜ 同步示例包
6. ⬜ 文档化字段映射规则
