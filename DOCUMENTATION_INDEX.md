# 📖 文档索引

> RoxyCode 角色商城完整文档导航

## 🚀 快速开始

### 新手必读 (按顺序)

1. **[QUICKSTART.md](QUICKSTART.md)** - 3 步快速开始 ⭐ 第一步
2. **[IMPLEMENTATION_GUIDE_V2.md](IMPLEMENTATION_GUIDE_V2.md)** - 完整实施指南 ⭐ 第二步
3. **[DEVELOPMENT_PLAN_V2.md](docs/implementation/DEVELOPMENT_PLAN_V2.md)** - 详细开发计划 ⭐ 第三步

### 核心参考

- **[CHANGELOG.md](CHANGELOG.md)** - v2.0 变更日志
- **[README.md](README.md)** - 项目概述

---

## 📂 文档结构

```
RoxyStore/
├── QUICKSTART.md                           ⭐ 快速开始
├── IMPLEMENTATION_GUIDE_V2.md              ⭐ 实施指南 v2.0
├── README.md                               项目概述
├── CHANGELOG.md                            变更日志
│
├── docs/
│   ├── implementation/                     实施文档
│   │   ├── DEVELOPMENT_PLAN_V2.md          ⭐ 开发计划 v2.0
│   │   ├── 00-overview.md                  概览
│   │   ├── 01-phase0-initialization.md     阶段 0: 初始化
│   │   └── modules/                        核心模块
│   │       ├── upload-parser-v2.md         ⭐ 上传解析 v2.0
│   │       ├── security-scanner-v2.md      ⭐ 安全扫描 v2.0
│   │       ├── upload-parser.md            (已废弃)
│   │       └── security-scanner.md         (已废弃)
│   │
│   └── architecture/                       架构设计
│       ├── database-design-v2.md           ⭐ 数据库设计 v2.0
│       ├── contract-alignment.md           ⭐ 契约对齐策略
│       ├── cli-integration.md              ⭐ CLI 集成规范
│       └── database-design.md              (已废弃)
│
└── contracts/                              契约定义
    ├── README.md                           契约管理说明
    ├── schemas/                            JSON Schema
    │   ├── manifest.v1.schema.json         Manifest 定义
    │   ├── character.v1.schema.json        Character 定义
    │   ├── scan-report.v1.schema.json      扫描报告
    │   └── preview-model.v1.schema.json    预览模型
    └── examples/                           示例
        └── roxy-sensei-manifest.json       示例 manifest
```

---

## 📚 分类文档

### 🎯 快速开始

| 文档 | 用途 | 阅读时间 |
|------|------|----------|
| [QUICKSTART.md](QUICKSTART.md) | 3 步快速开始 | 5 分钟 |
| [README.md](README.md) | 项目概述 | 10 分钟 |

### 📋 规划与计划

| 文档 | 用途 | 阅读时间 |
|------|------|----------|
| [IMPLEMENTATION_GUIDE_V2.md](IMPLEMENTATION_GUIDE_V2.md) | 完整实施指南 | 30 分钟 |
| [DEVELOPMENT_PLAN_V2.md](docs/implementation/DEVELOPMENT_PLAN_V2.md) | 详细开发计划 | 45 分钟 |
| [00-overview.md](docs/implementation/00-overview.md) | 实施概览 | 20 分钟 |

### 🏗️ 架构设计

| 文档 | 用途 | 阅读时间 |
|------|------|----------|
| [database-design-v2.md](docs/architecture/database-design-v2.md) | 数据库设计 v2.0 | 30 分钟 |
| [contract-alignment.md](docs/architecture/contract-alignment.md) | 契约对齐策略 | 25 分钟 |
| [cli-integration.md](docs/architecture/cli-integration.md) | CLI 集成规范 | 30 分钟 |

### 💻 实施细节

| 文档 | 用途 | 阅读时间 |
|------|------|----------|
| [01-phase0-initialization.md](docs/implementation/01-phase0-initialization.md) | 阶段 0 实施 | 40 分钟 |
| [upload-parser-v2.md](docs/implementation/modules/upload-parser-v2.md) | 上传解析实现 | 45 分钟 |
| [security-scanner-v2.md](docs/implementation/modules/security-scanner-v2.md) | 安全扫描实现 | 30 分钟 |

### 📜 契约与规范

| 文档 | 用途 | 阅读时间 |
|------|------|----------|
| [contracts/README.md](contracts/README.md) | 契约管理说明 | 15 分钟 |
| [manifest.v1.schema.json](contracts/schemas/manifest.v1.schema.json) | Manifest Schema | - |
| [character.v1.schema.json](contracts/schemas/character.v1.schema.json) | Character Schema | - |

### 📝 变更与历史

| 文档 | 用途 | 阅读时间 |
|------|------|----------|
| [CHANGELOG.md](CHANGELOG.md) | v2.0 变更日志 | 15 分钟 |

---

## 🎓 学习路径

### 路径 1: 快速入门 (1 小时)

```
1. QUICKSTART.md (5 分钟)
   ↓
2. README.md (10 分钟)
   ↓
3. IMPLEMENTATION_GUIDE_V2.md (30 分钟)
   ↓
4. 执行 ./init-project.sh
   ↓
5. 启动 Docker Compose
```

### 路径 2: 架构理解 (2 小时)

```
1. IMPLEMENTATION_GUIDE_V2.md (30 分钟)
   ↓
2. database-design-v2.md (30 分钟)
   ↓
3. contract-alignment.md (25 分钟)
   ↓
4. cli-integration.md (30 分钟)
```

### 路径 3: 开发准备 (4 小时)

```
1. DEVELOPMENT_PLAN_V2.md (45 分钟)
   ↓
2. 01-phase0-initialization.md (40 分钟)
   ↓
3. upload-parser-v2.md (45 分钟)
   ↓
4. security-scanner-v2.md (30 分钟)
   ↓
5. 创建后端项目
   ↓
6. 创建前端项目
```

---

## 🔍 按角色阅读

### 项目经理 / 产品经理

**必读**:
1. README.md - 项目概述
2. IMPLEMENTATION_GUIDE_V2.md - 实施指南
3. DEVELOPMENT_PLAN_V2.md - 开发计划
4. CHANGELOG.md - v2.0 变更

**预计时间**: 2 小时

### 架构师

**必读**:
1. IMPLEMENTATION_GUIDE_V2.md - 实施指南
2. database-design-v2.md - 数据库设计
3. contract-alignment.md - 契约对齐
4. cli-integration.md - CLI 集成

**预计时间**: 3 小时

### 后端开发

**必读**:
1. QUICKSTART.md - 快速开始
2. DEVELOPMENT_PLAN_V2.md - 开发计划
3. 01-phase0-initialization.md - 阶段 0
4. upload-parser-v2.md - 上传解析
5. security-scanner-v2.md - 安全扫描
6. database-design-v2.md - 数据库设计

**预计时间**: 4 小时

### 前端开发

**必读**:
1. QUICKSTART.md - 快速开始
2. IMPLEMENTATION_GUIDE_V2.md - 实施指南
3. 01-phase0-initialization.md - 阶段 0
4. cli-integration.md - CLI 集成 (了解 API)
5. contracts/schemas/*.json - 类型定义

**预计时间**: 2.5 小时

### 测试工程师

**必读**:
1. IMPLEMENTATION_GUIDE_V2.md - 实施指南
2. upload-parser-v2.md - 上传解析测试
3. security-scanner-v2.md - 安全扫描测试
4. contract-alignment.md - 契约测试

**预计时间**: 3 小时

---

## 📊 文档状态

### ✅ 当前版本 (v2.0)

| 文档 | 状态 | 最后更新 |
|------|------|----------|
| QUICKSTART.md | ✅ 完成 | 2026-07-03 |
| IMPLEMENTATION_GUIDE_V2.md | ✅ 完成 | 2026-07-03 |
| DEVELOPMENT_PLAN_V2.md | ✅ 完成 | 2026-07-03 |
| database-design-v2.md | ✅ 完成 | 2026-07-03 |
| contract-alignment.md | ✅ 完成 | 2026-07-03 |
| cli-integration.md | ✅ 完成 | 2026-07-03 |
| upload-parser-v2.md | ✅ 完成 | 2026-07-03 |
| security-scanner-v2.md | ✅ 完成 | 2026-07-03 |
| CHANGELOG.md | ✅ 完成 | 2026-07-03 |

### ⚠️ 已废弃 (v1.0)

| 文档 | 状态 | 原因 |
|------|------|------|
| IMPLEMENTATION_GUIDE.md | 已废弃 | 使用 v2.0 |
| database-design.md | 已废弃 | 使用 v2.0 |
| upload-parser.md | 已废弃 | 使用 v2.0 |
| security-scanner.md | 已废弃 | 使用 v2.0 |

---

## 🆘 常见问题

### Q: 从哪里开始？
**A**: 阅读 [QUICKSTART.md](QUICKSTART.md)，然后执行 `./init-project.sh`

### Q: v1.0 和 v2.0 有什么区别？
**A**: 查看 [CHANGELOG.md](CHANGELOG.md) 的详细变更说明

### Q: 如何理解契约对齐？
**A**: 阅读 [contract-alignment.md](docs/architecture/contract-alignment.md)

### Q: 数据库表名为什么改了？
**A**: 从 `role_package` 改为 `character_package`，与 RoxyCode 命名一致

### Q: 如何与 RoxyCode CLI 集成？
**A**: 阅读 [cli-integration.md](docs/architecture/cli-integration.md)

### Q: 找不到某个文档怎么办？
**A**: 使用本索引文档快速定位，或查看目录结构

---

## 🔗 外部资源

- **RoxyCode 仓库**: https://github.com/roxycode/roxycode
- **RoxyCode 文档**: https://docs.roxycode.dev
- **角色包规范**: https://docs.roxycode.dev/character-packages
- **问题反馈**: https://github.com/roxycode/marketplace/issues

---

## 📞 获取帮助

### 文档问题
- 📧 提交 Issue: https://github.com/roxycode/marketplace/issues
- 💬 讨论区: https://github.com/roxycode/marketplace/discussions

### 技术支持
- 📖 查看文档: 本索引
- 🔍 搜索问题: GitHub Issues
- 💡 提问: GitHub Discussions

---

## ✅ 文档更新检查清单

在更新文档时，确保：

- [ ] 版本号一致 (v2.0)
- [ ] 日期更新
- [ ] 交叉引用正确
- [ ] 代码示例可运行
- [ ] 链接有效
- [ ] 更新本索引文档
- [ ] 更新 CHANGELOG.md

---

**最后更新**: 2026-07-03  
**维护者**: RoxyCode 团队  
**文档版本**: v2.0
