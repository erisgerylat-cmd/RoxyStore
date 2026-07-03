# RoxyCode 角色商城

> AI 编程搭档的应用商店 - 发现、分享与交易角色包

[![Version](https://img.shields.io/badge/version-2.0-blue.svg)](CHANGELOG.md)
[![Documentation](https://img.shields.io/badge/docs-complete-green.svg)](DOCUMENTATION_INDEX.md)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

---

## 📖 文档导航

### 🚀 快速开始
- **[QUICKSTART.md](QUICKSTART.md)** - 3 步快速开始 ⭐ 立即开始
- **[IMPLEMENTATION_GUIDE_V2.md](IMPLEMENTATION_GUIDE_V2.md)** - 完整实施指南 v2.0 ⭐ 必读
- **[DOCUMENTATION_INDEX.md](DOCUMENTATION_INDEX.md)** - 完整文档索引

### 📋 核心文档
- **[DEVELOPMENT_PLAN_V2.md](docs/implementation/DEVELOPMENT_PLAN_V2.md)** - 详细开发计划
- **[CHANGELOG.md](CHANGELOG.md)** - v2.0 变更日志
- **[数据库设计 v2.0](docs/architecture/database-design-v2.md)** - 表结构与字段映射
- **[契约对齐策略](docs/architecture/contract-alignment.md)** - Schema 管理
- **[CLI 集成规范](docs/architecture/cli-integration.md)** - API 设计

---

## 🎯 项目简介

### 一句话定位

RoxyCode 角色商城是"AI 编程搭档"的应用商店——用户下载的不是皮肤，而是一整套会影响 AI 解释风格、审查重点、风险偏好和工作流程的**编程人格**。

### 核心差异化

传统主题商城卖的是"外观"，RoxyCode 角色商城卖的是**"行为 + 外观 + 世界观"三位一体**：

| 层级 | 内容 | 商城呈现 |
|------|------|----------|
| **行为层** | `explanationStyle` / `reviewFocus` / `riskPreference` | 行为画像卡 - 让用户选择"话痨教学型"还是"精简果断型" |
| **表现层** | `theme` / `statusText` / `companion` / `splash` | 实时预览 - 终端配色、状态栏文案、小伙伴动画 |
| **世界观层** | `easterEggs` / `errorMessages` / `systemPromptPersona` | 角色卡 - 来源作品、性格标签、台词样例 |

### 关键特性 ⭐

- **行为画像卡**: 按解释风格、风险偏好筛选角色
- **实时预览**: 网页模拟终端，预览配色和交互
- **安全徽章**: 透明化展示 hooks/workflows/prompts/tools 风险
- **CLI 集成**: `/character install <name>` 一键安装
- **双重校验**: 商城扫描 + CLI 本地再次校验
- **契约对齐**: 与 RoxyCode 完全对齐的角色包格式

---

## 🏗️ 技术架构 v2.0

### 技术栈

**后端**:
- Spring Boot 3 + Java 17
- MySQL 8 (数据存储)
- Redis 7 (缓存/限流/榜单)
- MinIO (对象存储)
- JSON Schema Validator

**前端**:
- Vue 3 + TypeScript
- Vite (构建工具)
- Element Plus (UI 组件)
- Pinia (状态管理)
- Xterm.js (终端预览)

**契约**:
- JSON Schema (从 RoxyCode 生成)
- OpenAPI 3 (API 规范)

### 架构风格

**模块化单体 + 前后端分离 + 契约驱动**

```
浏览器 (Vue 3) ←→ Nginx ←→ Spring Boot ←→ MySQL/Redis/MinIO
                                      ↓
                           JSON Schema 契约校验
```

### 核心模块

1. **认证鉴权**: JWT + RBAC
2. **角色包上传**: Zip Slip 防护 + 双 Schema 校验
3. **安全扫描**: 插件化规则 + 徽章生成
4. **审核工作台**: 状态机 + 人工审核
5. **商城搜索**: 行为画像筛选 + 推荐
6. **实时预览**: Xterm.js 终端模拟
7. **CLI 集成**: 预签名下载 + SHA-256 校验

---

## 🆕 v2.0 重大变更

### 命名统一

| v1.0 | v2.0 ✅ |
|------|---------|
| `role_packages` | `character_packages` |
| `manifest.slug` | `manifest.name` |
| RolePackage | CharacterPackage |

### 契约对齐

**RoxyCode 是事实源**:
```
RoxyCode (源头)
  ├── CharacterSchema.ts
  ├── ManifestSchema.ts
  └── CustomCharacterLoader.ts
      ↓ 生成/同步
RoxyStore (消费者)
  ├── contracts/schemas/*.json
  ├── 后端 JSON Schema 校验
  └── 前端 TypeScript 类型
```

### 双重校验

```
商城上传: Schema 校验 + 路径安全 + 安全扫描
    ↓
CLI 下载: SHA-256 校验 + 本地 Schema + 本地扫描
```

详细变更: [CHANGELOG.md](CHANGELOG.md)

---

## 🚀 快速开始

### 1. 环境准备

```bash
java -version    # 需要 17+
node -v          # 需要 18+
docker -v        # 需要 20+
mvn -v           # 需要 3.9+
```

### 2. 克隆项目

```bash
git clone https://github.com/roxycode/marketplace.git
cd marketplace
```

### 3. 初始化

```bash
# 运行初始化脚本
./init-project.sh
```

### 4. 启动基础设施

```bash
cd infra
docker-compose up -d

# 验证
docker ps  # 应看到 MySQL, Redis, MinIO
```

### 5. 启动后端

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

访问: http://localhost:8080/api/health

### 6. 启动前端

```bash
cd frontend
npm install
npm run dev
```

访问: http://localhost:5173

详细步骤: [QUICKSTART.md](QUICKSTART.md)

---

## 📅 开发路线图

### MVP 里程碑 (6-8 周)

| 阶段 | 时间 | 核心交付 | 状态 |
|------|------|----------|------|
| 阶段 0 | Week 1 | 项目骨架 + 基础设施 | ⬜ |
| 阶段 1 | Week 2 | 契约同步 + 数据库迁移 | ⬜ |
| 阶段 2 | Week 3 | 认证鉴权 + 上传解析 (启动) | ⬜ |
| 阶段 3 | Week 4 | 上传解析 (完成) + 安全扫描 | ⬜ |
| 阶段 4 | Week 5 | 审核工作台 + 发布流程 | ⬜ |
| 阶段 5 | Week 6 | CLI 集成 API + 下载 | ⬜ |
| 阶段 6 | Week 7 | 行为画像 + 实时预览 | ⬜ |
| 阶段 7 | Week 8 | 测试加固 + 部署上线 | ⬜ |

详细计划: [DEVELOPMENT_PLAN_V2.md](docs/implementation/DEVELOPMENT_PLAN_V2.md)

---

## 🔐 安全设计

### 关键安全特性

#### 1. Zip Slip 防护
```java
Path resolved = baseDir.resolve(entryName).normalize();
if (!resolved.startsWith(baseDir.normalize())) {
    throw new SecurityException("路径穿越攻击");
}
```

#### 2. 路径安全规则 (与 RoxyCode 一致)
- ❌ 绝对路径: `/etc/passwd`
- ❌ Windows 盘符: `C:\Windows`
- ❌ 路径穿越: `../secret.txt`
- ❌ URL: `http://evil.com/payload`
- ✅ 相对路径: `assets/icon.png`

#### 3. SHA-256 强制校验
```typescript
const localSha256 = await calculateSha256(file);
if (localSha256 !== downloadInfo.sha256) {
    throw new Error('文件校验失败');
}
```

#### 4. 扩展风险分级
- 🟢 **SAFE**: 纯角色 (无扩展)
- 🟡 **LOW**: 有 prompts
- 🟠 **MEDIUM**: 有 workflows
- 🔴 **HIGH**: 有 hooks
- ⚫ **CRITICAL**: 有危险 hooks/工具

---

## 📊 项目结构

```
RoxyStore/
├── backend/                      # Spring Boot 后端
│   ├── src/main/
│   │   ├── java/com/roxy/store/
│   │   │   ├── common/           # 通用组件
│   │   │   ├── auth/             # 认证鉴权
│   │   │   ├── character_package/# 角色包管理
│   │   │   ├── scan/             # 安全扫描
│   │   │   └── storage/          # 对象存储
│   │   └── resources/
│   │       ├── db/migration/     # Flyway 迁移
│   │       └── schemas/          # JSON Schema
│   └── pom.xml
│
├── frontend/                     # Vue 3 前端
│   ├── src/
│   │   ├── api/                  # API 客户端
│   │   ├── components/           # 组件
│   │   ├── views/                # 页面
│   │   ├── stores/               # Pinia 状态
│   │   └── router/               # 路由
│   └── package.json
│
├── contracts/                    # 契约定义
│   ├── schemas/                  # JSON Schema
│   │   ├── manifest.v1.schema.json
│   │   ├── character.v1.schema.json
│   │   ├── scan-report.v1.schema.json
│   │   └── preview-model.v1.schema.json
│   └── examples/                 # 示例
│
├── infra/                        # 基础设施
│   ├── docker-compose.yml
│   ├── nginx/
│   └── minio/
│
└── docs/                         # 文档
    ├── implementation/           # 实施文档
    └── architecture/             # 架构设计
```

---

## 🧪 测试策略

### 测试类型

- **契约测试**: 验证 RoxyStore 与 RoxyCode schema 一致
- **单元测试**: 路径安全、Schema 校验、业务逻辑
- **集成测试**: 上传流程、扫描流程、审核流程
- **安全测试**: Zip Slip、SQL 注入、XSS
- **E2E 测试**: 完整上传-审核-下载流程

### 覆盖率目标

- 单元测试: 80%+
- 集成测试: 核心流程 100%
- 契约测试: 所有 schema 100%

---

## 🤝 贡献指南

### 开发流程

1. Fork 项目
2. 创建特性分支 (`git checkout -b feature/amazing-feature`)
3. 提交更改 (`git commit -m 'Add amazing feature'`)
4. 推送到分支 (`git push origin feature/amazing-feature`)
5. 创建 Pull Request

### 代码规范

- 后端: Google Java Style Guide
- 前端: Vue 3 官方风格指南
- 提交: Conventional Commits

详见: [CONTRIBUTING.md](CONTRIBUTING.md) (待创建)

---

## 📜 许可证

本项目采用 MIT 许可证 - 详见 [LICENSE](LICENSE) 文件

---

## 🔗 相关链接

- **RoxyCode 仓库**: https://github.com/roxycode/roxycode
- **RoxyCode 文档**: https://docs.roxycode.dev
- **角色包规范**: https://docs.roxycode.dev/character-packages
- **问题反馈**: https://github.com/roxycode/marketplace/issues
- **讨论区**: https://github.com/roxycode/marketplace/discussions

---

## 📞 联系方式

- 📧 **邮箱**: support@roxycode.dev
- 💬 **Discord**: https://discord.gg/roxycode
- 🐦 **Twitter**: @RoxyCode

---

## 🙏 致谢

感谢 RoxyCode 团队提供清晰的角色包规范和 CLI 实现参考。

---

**当前版本**: v2.0  
**最后更新**: 2026-07-03  
**维护者**: RoxyCode 团队
