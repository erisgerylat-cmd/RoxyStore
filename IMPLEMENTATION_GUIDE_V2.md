# RoxyCode 角色商城 - 完整实施指南 v2.0

> 基于新架构更新：character_packages 命名、契约对齐、CLI 集成

## 📋 快速导航

- **开发计划 v2**: [DEVELOPMENT_PLAN_V2.md](docs/implementation/DEVELOPMENT_PLAN_V2.md) ⭐ 最新
- **阶段 0**: [项目初始化](docs/implementation/01-phase0-initialization.md)  
- **核心模块**: [上传解析 v2](docs/implementation/modules/upload-parser-v2.md) | [安全扫描 v2](docs/implementation/modules/security-scanner-v2.md)
- **架构**: [数据库设计 v2](docs/architecture/database-design-v2.md) | [契约对齐](docs/architecture/contract-alignment.md) | [CLI 集成](docs/architecture/cli-integration.md)

---

## 🆕 v2.0 核心变更

### 1. 命名统一

| 旧版本 | v2.0 | 原因 |
|--------|------|------|
| `role_package` | `character_package` ✅ | 与 RoxyCode 一致 |
| `manifest.slug` | `manifest.name` ✅ | RoxyCode schema 标准 |
| RolePackage | CharacterPackage ✅ | 避免与 RBAC 混淆 |

### 2. 架构优化

**包-版本分离**:
```
character_packages (包级别)
  ├── name = manifest.name (全局唯一)
  ├── total_downloads
  ├── favorite_count
  └── owner_id
      ↓
character_package_versions (版本级别)
  ├── version = manifest.version
  ├── manifest_json (完整快照)
  ├── character_json (完整快照)
  ├── status (状态机)
  └── scan_report
```

### 3. 契约对齐

**RoxyCode 是事实源**:
```
RoxyCode (源头)
  ├── CharacterSchema.ts
  ├── ManifestSchema.ts
  └── CustomCharacterLoader.ts
      ↓ 生成/同步
RoxyStore (消费者)
  ├── contracts/schemas/*.schema.json
  ├── 后端 JSON Schema 校验
  └── 前端 TypeScript 类型
```

### 4. 双重安全校验

```
商城上传:
  ↓
Schema 校验 + 路径安全 + 安全扫描
  ↓
发布到商城
  ↓
CLI 下载:
  ↓
SHA-256 校验 (强制)
  ↓
本地再次 Schema 校验
  ↓
本地路径安全扫描
  ↓
风险二次确认
  ↓
安装
```

---

## 🎯 项目目标

构建一个安全、可靠的 AI 编程角色包交易平台，实现：
- ✅ 与 RoxyCode CLI 完全对齐的角色包格式
- ✅ 安全的上传、解析、扫描流程
- ✅ 人工审核与发布管理
- ✅ CLI 集成的下载与安装
- ✅ 基于行为画像的推荐系统
- ✅ 实时预览功能

**交付周期**: 6-8 周 (MVP)

---

## 🏗️ 技术架构

### 技术栈
- **后端**: Spring Boot 3 + Java 17 + MySQL 8 + Redis 7 + MinIO
- **前端**: Vue 3 + TypeScript + Vite + Element Plus
- **契约**: JSON Schema (从 RoxyCode 生成)
- **CLI**: RoxyCode `/character install` 命令

### 核心差异化
- **行为画像卡** ⭐: 按解释风格、风险偏好筛选角色
- **实时预览** ⭐: 网页模拟终端，预览配色和交互  
- **安全徽章** ⭐: 透明化展示角色包风险等级
- **CLI 集成** ⭐: 一键安装，SHA-256 强制校验

---

## 🚀 快速开始

### 1. 环境准备
```bash
java -version    # 需要 17+
node -v          # 需要 18+
docker -v        # 需要 20+
mvn -v           # 需要 3.9+
```

### 2. 初始化项目
```bash
# 运行初始化脚本
./init-project.sh

# 或手动创建目录
mkdir -p backend/src/main/java/com/roxy/store/{common,auth,character_package,scan,storage}
mkdir -p frontend/src/{api,components,views,stores}
mkdir -p contracts/{schemas,examples}
mkdir -p infra/{docker,nginx,minio}
```

### 3. 启动基础设施
```bash
cd infra
docker-compose up -d

# 验证
docker ps  # 应看到 MySQL, Redis, MinIO
```

### 4. 启动后端
```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

访问: http://localhost:8080/api/health

### 5. 启动前端
```bash
cd frontend
npm install
npm run dev
```

访问: http://localhost:5173

---

## 📅 实施路线图 v2.0

### 关键里程碑

| 里程碑 | 时间 | 状态 | 核心交付 |
|--------|------|------|----------|
| M0 | Week 1 | ⬜ | 项目骨架 + 基础设施 |
| M1 | Week 2 | ⬜ | 契约同步 + 数据库迁移 |
| M2 | Week 3 | ⬜ | 认证鉴权 + 上传解析 (启动) |
| M3 | Week 4 | ⬜ | 上传解析 (完成) + 安全扫描 |
| M4 | Week 5 | ⬜ | 审核工作台 + 发布流程 |
| M5 | Week 6 | ⬜ | CLI 集成 API + 下载 |
| M6 | Week 7 | ⬜ | 行为画像 + 实时预览 |
| M7 | Week 8 | ⬜ | 测试加固 + 部署上线 |

详细计划见: [DEVELOPMENT_PLAN_V2.md](docs/implementation/DEVELOPMENT_PLAN_V2.md)

---

## 🔐 安全设计 v2.0

### 关键安全特性

#### 1. Zip Slip 防护 (与 RoxyCode 一致)
```java
Path resolved = baseDir.resolve(entryName).normalize();
if (!resolved.startsWith(baseDir.normalize())) {
    throw new SecurityException("路径穿越攻击");
}
```

#### 2. 路径安全规则
禁止:
- ❌ 绝对路径: `/etc/passwd`
- ❌ Windows 盘符: `C:\Windows`
- ❌ 路径穿越: `../secret.txt`
- ❌ URL: `http://evil.com/payload`

允许:
- ✅ 相对路径: `assets/icon.png`
- ✅ 子目录: `i18n/zh-CN.json`

#### 3. SHA-256 强制校验
```typescript
// CLI 下载后
const localSha256 = await calculateSha256(downloadedFile);
if (localSha256 !== downloadInfo.sha256) {
    throw new Error('SHA-256 mismatch');
}
```

#### 4. 双重校验
```
商城: Schema 校验 + 路径安全 + 安全扫描
  ↓
CLI: SHA-256 校验 + 本地 Schema + 本地路径扫描
```

#### 5. 扩展风险分级
- 🟢 **SAFE**: 纯角色 (无扩展)
- 🟡 **LOW**: 有 prompts
- 🟠 **MEDIUM**: 有 workflows
- 🔴 **HIGH**: 有 hooks
- ⚫ **CRITICAL**: 有危险 hooks/工具

### 安全检查清单
- ✅ Zip Slip 防护
- ✅ 文件大小限制 (20MB)
- ✅ 扩展名白名单
- ✅ 可执行文件检测
- ✅ 路径安全 (与 RoxyCode 一致)
- ✅ manifest + character 双重校验
- ✅ 引用文件存在性校验
- ✅ SHA-256 完整性校验
- ✅ CLI 本地再次扫描
- ✅ JWT + RBAC
- ✅ 预签名 URL
- ✅ 下载限流
- ✅ 审计日志

---

## 📊 核心模块 v2.0

### 1. 契约管理

**从 RoxyCode 生成**:
```bash
# 在 RoxyCode 仓库
cd src/aesthetic/character
npx zod-to-json-schema CharacterSchema.ts > character.v1.schema.json

# 复制到 RoxyStore
cp *.schema.json ~/RoxyStore/contracts/schemas/
```

**CI 检查**:
```yaml
- name: Check Schema Alignment
  run: |
    diff roxycode-schema.json roxystore-schema.json
    if [ $? -ne 0 ]; then
      echo "❌ Schema drift detected!"
      exit 1
    fi
```

### 2. 角色包上传解析 v2.0

**关键变更**:
- ✅ 使用 `manifest.name` (不再使用 slug)
- ✅ 同时校验 manifest + character
- ✅ character 入口: `manifest.contributes.character ?? manifest.main ?? "character.json"`
- ✅ 路径安全与 RoxyCode 一致
- ✅ 生成预览模型和扩展摘要

**核心流程**:
```
用户上传 .roxychar
  ↓
安全解压 (Zip Slip 防护)
  ↓
定位 manifest.json
  ↓
ManifestSchema 校验
  ↓
定位 character.json (按优先级)
  ↓
CharacterSchema 校验
  ↓
校验所有引用路径
  ↓
生成解析结果
  - manifest
  - character
  - behaviorProfile
  - previewModel
  - extensionSummary
  ↓
创建/更新 character_packages
  ↓
创建 character_package_versions
  - manifest_json (完整快照)
  - character_json (完整快照)
  ↓
触发安全扫描
```

**详细实现**: [upload-parser-v2.md](docs/implementation/modules/upload-parser-v2.md)

### 3. CLI 集成 API

**下载流程**:
```
CLI: /character install roxy-sensei
  ↓
GET /api/packages/roxy-sensei
  ↓
检查 manifest.engines.roxycode 兼容性
  ↓
POST /api/packages/roxy-sensei/versions/1.2.0/download
  ← 返回: downloadUrl + sha256 + risk
  ↓
展示风险摘要 (如有 hooks)
  ↓
用户确认
  ↓
下载 .roxychar
  ↓
计算 SHA-256，与返回值比对
  ↓
本地再次 Schema 校验
  ↓
本地路径安全扫描
  ↓
CharacterPackageManager.installPackage()
  ↓
安装成功
```

**下载 API 响应**:
```json
{
  "downloadUrl": "https://cdn.roxystore.dev/...",
  "expiresAt": "2026-07-03T12:05:00Z",
  "sha256": "a3b5c8d9e2f1...",
  "size": 1024000,
  "manifest": { ... },
  "risk": {
    "level": "SAFE",
    "badges": ["PURE_CHARACTER", "OFFICIAL_VERIFIED"],
    "hasHooks": false,
    "hasWorkflows": false,
    "hasPrompts": false,
    "hasTools": false,
    "warnings": []
  }
}
```

**详细规范**: [cli-integration.md](docs/architecture/cli-integration.md)

### 4. 数据库设计 v2.0

**核心表**:

```sql
-- 包级别 (包名全局唯一)
CREATE TABLE character_packages (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL UNIQUE,  -- manifest.name
    display_name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    author_name VARCHAR(100) NOT NULL,
    owner_id BIGINT NOT NULL,
    latest_version_id BIGINT NULL,
    total_downloads BIGINT DEFAULT 0,
    favorite_count INT DEFAULT 0,
    is_official BOOLEAN DEFAULT FALSE,
    -- ...
);

-- 版本级别 (同包不同版本)
CREATE TABLE character_package_versions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    package_id BIGINT NOT NULL,
    version VARCHAR(50) NOT NULL,
    manifest_json JSON NOT NULL,
    character_json JSON NOT NULL,
    status ENUM('UPLOADED', 'PARSING', ...) DEFAULT 'UPLOADED',
    file_sha256 CHAR(64) NOT NULL UNIQUE,
    file_size BIGINT NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    download_count INT DEFAULT 0,
    published_at TIMESTAMP NULL,
    -- ...
    UNIQUE KEY uk_package_version (package_id, version)
);
```

**字段映射**:
```
character_packages.name           = manifest.name
character_packages.display_name   = manifest.displayName
character_packages.author_name    = manifest.author.name
character_package_versions.version = manifest.version
manifest_json                     = 完整 manifest.json
character_json                    = 完整 character.json
```

**详细设计**: [database-design-v2.md](docs/architecture/database-design-v2.md)

---

## 🧪 测试策略 v2.0

### 契约测试 (新增)
```java
@Test
void manifestSchemaShouldMatchRoxyCode() {
    JsonSchema roxyStoreSchema = loadSchema("manifest.v1.schema.json");
    JsonSchema roxyCodeSchema = loadSchemaFromRoxyCode();
    
    assertEquals(
        roxyCodeSchema.getRequiredFields(),
        roxyStoreSchema.getRequiredFields()
    );
}
```

### 路径安全测试
```java
@ParameterizedTest
@ValueSource(strings = {
    "../etc/passwd",
    "/etc/passwd",
    "C:\\Windows\\system32",
    "http://evil.com/payload",
    "assets/../../secret.key"
})
void shouldRejectSamePathsAsRoxyCode(String path) {
    assertThrows(SecurityException.class, () -> {
        validatePackagePath(baseDir, path);
    });
}
```

### CLI 集成测试
```bash
# 端到端测试
/character install test-package

# 验证
✓ SHA-256 校验生效
✓ 本地再次扫描
✓ 风险确认提示
✓ 安装成功
```

---

## 🚢 部署指南

### Docker Compose

```yaml
services:
  backend:
    image: roxystore-backend:latest
    ports:
      - "8080:8080"
    environment:
      SPRING_PROFILES_ACTIVE: prod
      MYSQL_HOST: mysql
      REDIS_HOST: redis
      MINIO_ENDPOINT: http://minio:9000
  
  frontend:
    image: roxystore-frontend:latest
    ports:
      - "80:80"
  
  mysql:
    image: mysql:8.0
    volumes:
      - mysql-data:/var/lib/mysql
  
  redis:
    image: redis:7-alpine
  
  minio:
    image: minio/minio:latest
    command: server /data --console-address ":9001"
```

### Nginx

```nginx
server {
    listen 80;
    server_name roxystore.example.com;

    # 前端 SPA
    location / {
        root /var/www/roxystore;
        try_files $uri /index.html;
    }

    # API 代理
    location /api/ {
        proxy_pass http://backend:8080;
        client_max_body_size 20M;
    }
}
```

---

## ❓ FAQ v2.0

### Q: 为什么从 role_package 改为 character_package?
**A**: 与 RoxyCode 代码库命名一致，避免与 RBAC 的 role 概念混淆。

### Q: 为什么移除 manifest.slug?
**A**: RoxyCode 的 ManifestSchema 中没有 slug 字段，只有 name。商城必须与 RoxyCode 对齐。

### Q: manifest.name 如何保证全局唯一?
**A**: 数据库 `character_packages.name` 字段有唯一索引。首次上传时创建包记录，后续同名上传必须是同一 owner。

### Q: 商城扫描通过了，CLI 还需要再扫描吗?
**A**: 必须。双重校验策略：
1. 商城扫描确保上架质量
2. CLI 本地扫描防止传输篡改和中间人攻击
3. SHA-256 确保文件完整性

### Q: 如何保证 RoxyStore schema 与 RoxyCode schema 一致?
**A**: 
1. 从 RoxyCode 生成或复制 JSON Schema
2. CI 自动检查 schema drift
3. 契约测试确保解析一致

### Q: 包-版本分离有什么好处?
**A**: 
1. 收藏挂在包上，不因版本更新而失效
2. 统计数据聚合到包级别
3. 支持同一包的多个版本并存

---

## 📖 迁移指南 (从 v1.0 到 v2.0)

### 1. 数据库迁移

```sql
-- 重命名表
RENAME TABLE role_packages TO character_packages;
RENAME TABLE role_package_versions TO character_package_versions;
RENAME TABLE role_package_files TO character_package_files;

-- 移除 slug
ALTER TABLE character_packages DROP COLUMN slug;

-- 添加新字段
ALTER TABLE character_packages
ADD COLUMN author_name VARCHAR(100) NOT NULL AFTER description;
```

### 2. 代码迁移

```java
// 旧代码
@Entity
@Table(name = "role_packages")
public class RolePackage {
    private String slug;
}

// 新代码
@Entity
@Table(name = "character_packages")
public class CharacterPackage {
    // 移除 slug，使用 name
    private String name;  // = manifest.name
}
```

### 3. API 迁移

```
旧: GET /api/role-packages/{slug}
新: GET /api/packages/{name}

旧: POST /api/role-packages/upload
新: POST /api/packages/upload
```

---

## ✅ 验收清单 v2.0

### 契约对齐
- [ ] JSON Schema 从 RoxyCode 生成或同步
- [ ] 契约测试通过
- [ ] 示例包在 RoxyCode 和 RoxyStore 均可解析

### 数据库
- [ ] 使用 `character_packages` 表名
- [ ] 包-版本分离
- [ ] `name` 字段唯一索引
- [ ] 无 `slug` 字段

### 上传解析
- [ ] 使用 `manifest.name` 作为包名
- [ ] 同时校验 manifest + character
- [ ] character 入口定位正确
- [ ] 路径安全与 RoxyCode 一致
- [ ] 生成预览模型和扩展摘要
- [ ] manifest_json 和 character_json 完整存储

### CLI 集成
- [ ] 下载 API 返回 SHA-256
- [ ] 预签名 URL 5 分钟有效
- [ ] CLI SHA-256 校验生效
- [ ] CLI 本地再次扫描
- [ ] 风险二次确认

### 安全
- [ ] Zip Slip 防护生效
- [ ] 路径安全规则与 RoxyCode 一致
- [ ] 危险文件被阻断
- [ ] 扩展风险正确标记
- [ ] 双重校验流程完整

---

## 🎯 下一步行动

### 立即开始
1. ✅ 阅读 [DEVELOPMENT_PLAN_V2.md](docs/implementation/DEVELOPMENT_PLAN_V2.md)
2. ⬜ 从 RoxyCode 生成 JSON Schema
3. ⬜ 执行 `./init-project.sh`
4. ⬜ 创建数据库迁移脚本
5. ⬜ 实现 `CharacterPackageParser`

### 关键文档
- [开发计划 v2.0](docs/implementation/DEVELOPMENT_PLAN_V2.md) - 完整开发路线
- [数据库设计 v2.0](docs/architecture/database-design-v2.md) - 表结构和字段映射
- [契约对齐策略](docs/architecture/contract-alignment.md) - Schema 管理
- [CLI 集成规范](docs/architecture/cli-integration.md) - API 设计
- [上传解析 v2.0](docs/implementation/modules/upload-parser-v2.md) - 核心实现

---

## 🔗 资源链接

- **项目仓库**: https://github.com/roxycode/marketplace
- **RoxyCode 仓库**: https://github.com/roxycode/roxycode
- **问题反馈**: https://github.com/roxycode/marketplace/issues
- **文档站点**: https://docs.roxycode.dev/marketplace

---

**开始构建吧! 🚀**

**版本**: v2.0  
**更新日期**: 2026-07-03  
**维护者**: RoxyCode 团队
