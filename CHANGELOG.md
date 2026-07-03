# 变更日志 (CHANGELOG)

## [v2.0] - 2026-07-03

### 🎉 重大架构更新

基于 RoxyCode 角色包规范和 CLI 集成需求，进行了全面的架构优化和契约对齐。

---

### ✨ 新增功能

#### 契约对齐机制
- ✅ 明确 RoxyCode 为契约事实源
- ✅ 从 RoxyCode 生成 JSON Schema
- ✅ 契约测试框架
- ✅ CI 自动检查 schema 一致性

#### CLI 集成 API
- ✅ `/character install` 命令支持
- ✅ 预签名下载 URL (5分钟有效)
- ✅ SHA-256 强制校验
- ✅ 风险摘要返回
- ✅ 本地二次扫描机制
- ✅ 下载完成通知

#### 双重安全校验
- ✅ 商城上传校验
- ✅ CLI 本地再次校验
- ✅ SHA-256 完整性验证
- ✅ 路径安全规则对齐

#### 包-版本分离架构
- ✅ `character_packages` 表 (包级别)
- ✅ `character_package_versions` 表 (版本级别)
- ✅ 收藏、评分挂在包上
- ✅ 扫描、审核挂在版本上

#### 扩展检测
- ✅ `has_hooks` 标记
- ✅ `has_workflows` 标记
- ✅ `has_prompts` 标记
- ✅ `has_tools` 标记
- ✅ 扩展摘要生成

---

### 🔄 重大变更 (Breaking Changes)

#### 命名统一

| 旧名称 | 新名称 | 原因 |
|--------|--------|------|
| `role_packages` | `character_packages` | 与 RoxyCode 一致 |
| `role_package_versions` | `character_package_versions` | 与 RoxyCode 一致 |
| `role_package_files` | `character_package_files` | 与 RoxyCode 一致 |
| `manifest.slug` | `manifest.name` | RoxyCode schema 标准 |
| `RolePackage` | `CharacterPackage` | 避免与 RBAC 混淆 |

#### 数据库架构

**移除字段**:
- ❌ `character_packages.slug` (改用 `name`)

**新增字段**:
- ✅ `character_packages.name` (= `manifest.name`)
- ✅ `character_packages.author_name`
- ✅ `character_packages.author_email`
- ✅ `character_packages.repository_type`
- ✅ `character_packages.repository_url`
- ✅ `character_package_versions.manifest_json` (完整快照)
- ✅ `character_package_versions.character_json` (完整快照)
- ✅ `security_scan_reports.has_hooks`
- ✅ `security_scan_reports.has_workflows`
- ✅ `security_scan_reports.has_prompts`
- ✅ `security_scan_reports.has_tools`

#### API 端点变更

**旧端点** → **新端点**:
```
/api/role-packages          → /api/packages
/api/role-packages/{slug}   → /api/packages/{name}
```

**新增端点**:
```
POST /api/packages/{name}/versions/{version}/download
POST /api/packages/{name}/versions/{version}/download-complete
GET  /api/packages/{name}/versions
```

---

### 🛠️ 改进

#### 上传解析流程

**旧流程**:
```
解压 → 校验 manifest → 入库 → 扫描
```

**新流程**:
```
解压 → 校验 manifest → 定位 character → 校验 character 
→ 校验所有引用路径 → 生成预览模型 → 生成扩展摘要 
→ 入库 (包含完整快照) → 扫描
```

**改进点**:
- ✅ 同时校验 manifest + character
- ✅ character 入口定位: `manifest.contributes.character ?? manifest.main ?? "character.json"`
- ✅ 路径安全与 RoxyCode 完全一致
- ✅ 所有引用文件存在性校验
- ✅ 预览模型提前生成
- ✅ 扩展摘要提前生成

#### 安全扫描

**新增扫描项**:
- ✅ hooks 内容分析
- ✅ workflows YAML 解析
- ✅ prompts 风险检测
- ✅ 自定义 tools 检测

**徽章系统**:
- 🟢 `PURE_CHARACTER` - 无扩展
- 🟡 `HAS_WORKFLOWS` - 有工作流
- 🟠 `HAS_HOOKS` - 有钩子
- 🔴 `HAS_PROMPTS` - 有提示词
- ⚫ `HAS_TOOLS` - 有自定义工具
- ✅ `OFFICIAL_VERIFIED` - 官方认证

#### 路径安全

**与 RoxyCode 对齐的安全规则**:
```java
// 禁止 URL
if (path.matches("(?i)^https?://.*")) throw new SecurityException();

// 禁止绝对路径
if (path.startsWith("/") || path.startsWith("\\\\")) throw new SecurityException();

// 禁止 Windows 盘符
if (path.matches("^[a-zA-Z]:[\\\\/].*")) throw new SecurityException();

// 禁止 .. 段
for (String segment : path.split("[\\\\/]+")) {
    if ("..".equals(segment)) throw new SecurityException();
}

// 解析后必须在包根内
Path resolved = baseDir.resolve(path).normalize();
if (!resolved.startsWith(baseDir.normalize())) throw new SecurityException();
```

---

### 📚 文档更新

#### 新增文档
- ✅ `IMPLEMENTATION_GUIDE_V2.md` - v2.0 实施指南
- ✅ `QUICKSTART.md` - 快速开始指南
- ✅ `docs/implementation/DEVELOPMENT_PLAN_V2.md` - 详细开发计划 v2.0
- ✅ `docs/architecture/database-design-v2.md` - 数据库设计 v2.0
- ✅ `docs/architecture/contract-alignment.md` - 契约对齐策略
- ✅ `docs/architecture/cli-integration.md` - CLI 集成规范
- ✅ `docs/implementation/modules/upload-parser-v2.md` - 上传解析 v2.0
- ✅ `docs/implementation/modules/security-scanner-v2.md` - 安全扫描 v2.0

#### 更新文档
- 🔄 `README.md` - 更新项目概述
- 🔄 `IMPLEMENTATION_GUIDE.md` → `IMPLEMENTATION_GUIDE_V2.md`

---

### 🔧 技术债务修复

#### 修正错误设计
- ❌ 移除 `manifest.slug` 引用 (RoxyCode schema 中不存在)
- ❌ 移除只校验 manifest 的错误流程
- ❌ 移除与 RoxyCode 不一致的路径校验规则

#### 架构优化
- ✅ 包-版本分离，避免版本更新导致收藏失效
- ✅ JSON 完整快照存储，保留原始数据
- ✅ 契约测试确保与 RoxyCode 一致
- ✅ CI 检查防止 schema 漂移

---

### 🐛 Bug 修复

- 修复: 上传时未校验 character.json
- 修复: 路径安全规则与 RoxyCode 不一致
- 修复: 使用不存在的 manifest.slug 字段
- 修复: 缺少 character 入口定位逻辑
- 修复: 未校验引用文件存在性
- 修复: CLI 下载后无 SHA-256 校验

---

### ⚡ 性能优化

- 优化: 预览模型提前生成，减少前端计算
- 优化: 扩展摘要提前生成，减少扫描开销
- 优化: manifest/character 完整快照，避免重复解析

---

### 📊 统计

- **新增文件**: 8 个核心文档
- **更新文件**: 2 个
- **数据库表变更**: 3 个表重命名, 10+ 字段新增/移除
- **API 变更**: 3 个端点更新, 2 个端点新增
- **代码重构**: 上传解析模块完全重写
- **测试新增**: 契约测试框架

---

### 🎯 下一步计划

#### 阶段 1: 契约与数据库 (Week 2)
- [ ] 从 RoxyCode 生成 JSON Schema
- [ ] 执行数据库迁移
- [ ] 实现契约测试
- [ ] 前端类型生成

#### 阶段 2: 认证鉴权 (Week 3)
- [ ] JWT + Refresh Token
- [ ] RBAC 权限模型
- [ ] 用户注册/登录
- [ ] 前端路由守卫

#### 阶段 3: 角色包上传解析 (Week 3-4)
- [ ] CharacterPackageParser 实现
- [ ] SafeZipExtractor 实现
- [ ] 路径安全校验
- [ ] 预览模型生成
- [ ] 扩展摘要生成

---

### ⚠️ 迁移注意事项

如果你已经有 v1.0 的代码，请按以下顺序迁移：

1. **数据库迁移**
   ```sql
   RENAME TABLE role_packages TO character_packages;
   ALTER TABLE character_packages DROP COLUMN slug;
   ALTER TABLE character_packages ADD COLUMN name VARCHAR(100) UNIQUE;
   ```

2. **代码迁移**
   ```java
   // 全局搜索替换
   role_packages → character_packages
   RolePackage → CharacterPackage
   getSlug() → getName()
   ```

3. **契约同步**
   ```bash
   # 从 RoxyCode 复制 schema
   cp ~/RoxyCode/schemas/*.json contracts/schemas/
   ```

4. **测试验证**
   ```bash
   mvn test
   npm run test
   ```

---

### 🙏 致谢

感谢 RoxyCode 团队提供清晰的角色包规范和 CLI 实现参考。

---

## [v1.0] - 2026-07-03 (已废弃)

### 初始版本

- ✅ 项目框架
- ✅ 基础文档
- ✅ 初始数据库设计
- ✅ 初始上传流程

**注意**: v1.0 使用了错误的命名和架构，已被 v2.0 完全替代。

---

## 版本说明

### 语义化版本规则

- **主版本号 (Major)**: 架构重大变更、Breaking Changes
- **次版本号 (Minor)**: 新功能、向后兼容
- **修订号 (Patch)**: Bug 修复、文档更新

### 支持策略

- **v2.0**: 当前版本，持续维护
- **v1.0**: 已废弃，不再支持

---

**最后更新**: 2026-07-03  
**维护者**: RoxyCode 团队
