# RoxyStore 契约定义

> RoxyCode 角色包格式的 JSON Schema 事实源

## 概述

此目录是 RoxyStore 商城与 RoxyCode CLI 共享的**契约层**。

所有 schema 从 RoxyCode 仓库的 Zod 定义生成，双方**不各自维护**，以避免漂移。

详细对齐策略见 [契约对齐文档](../docs/architecture/contract-alignment.md)。

---

## 文件说明

```
contracts/
├── schemas/
│   ├── manifest.v1.schema.json       # 角色包 manifest.json 规范
│   ├── character.v1.schema.json      # 角色包 character.json 规范
│   ├── preview-model.v1.schema.json  # 安全预览模型（后端生成）
│   └── scan-report.v1.schema.json    # 安全扫描报告
└── openapi/
    └── (OpenAPI 规范，待补充)
```

---

## 核心规则

### 1. manifest.name 是唯一包名

`manifest.name` 直接映射到 `character_packages.name`，**无需单独 slug 字段**。

```json
{ "name": "roxy-sensei" }
```

→ 数据库: `character_packages.name = "roxy-sensei"`

---

### 2. character.json 入口解析顺序

```text
1. manifest.contributes.character (最高优先)
2. manifest.main
3. "character.json" (默认)
```

---

### 3. 路径安全规则 (所有路径字段均适用)

以下路径均**禁止**：

| 类型 | 示例 |
|---|---|
| Unix 绝对路径 | `/etc/passwd` |
| Windows 盘符路径 | `C:\Windows\system32` |
| 路径穿越 | `../secret.txt` |
| HTTP URL | `https://evil.com/payload` |
| 嵌套穿越 | `assets/../../secret.key` |

---

### 4. 安全徽章映射

| 徽章 | 触发条件 | 安装时行为 |
|---|---|---|
| 🟢 PURE_CHARACTER | 无任何扩展 | 直接安装 |
| 🔵 HAS_PROMPTS | 有 prompts | 提示，无需确认 |
| 🟡 HAS_WORKFLOWS | 有 workflows | 提示，建议确认 |
| 🟠 HAS_HOOKS | 有 hooks | **要求用户确认** |
| 🟠 HAS_COMMAND_HOOKS | hooks 含命令执行 | **要求用户确认** |
| 🔴 BLOCKER | 严重风险 | 阻断安装 |
| ✅ OFFICIAL_VERIFIED | 官方认证 | 展示认证标记 |

---

## 消费方式

### RoxyStore 后端 (Java)

```java
JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
JsonSchema schema = factory.getSchema(
    new ClassPathResource("schemas/manifest.v1.schema.json").getInputStream()
);
Set<ValidationMessage> errors = schema.validate(objectMapper.readTree(manifestJson));
```

### RoxyStore 前端 (TypeScript)

```bash
# 使用 json-schema-to-typescript 生成类型
npx json-schema-to-typescript contracts/schemas/manifest.v1.schema.json \
  > frontend/src/types/Manifest.ts
```

### RoxyCode CLI (已有 Zod，引用 JSON Schema 做双向验证)

```typescript
import { ManifestSchema } from './CharacterSchema.js';
ManifestSchema.parse(rawJson);
```

---

## 更新流程

```bash
# 1. 从 RoxyCode 生成 JSON Schema
cd ~/RoxyCode
npx zod-to-json-schema src/aesthetic/character/CharacterSchema.ts \
  > /tmp/character.v1.schema.json

# 2. 比对差异
diff /tmp/character.v1.schema.json contracts/schemas/character.v1.schema.json

# 3. 有变更则更新
cp /tmp/character.v1.schema.json contracts/schemas/character.v1.schema.json

# 4. 同步前端类型
npx json-schema-to-typescript contracts/schemas/character.v1.schema.json \
  > frontend/src/types/CharacterJson.ts

# 5. 运行契约测试
mvn test -Dtest=ContractAlignmentTest
```

---

## Schema 版本

当前所有 schema 为 v1，与 RoxyCode v0.x 系列对齐。

v2 迁移时，新旧文件并存，命名为 `manifest.v2.schema.json`。
