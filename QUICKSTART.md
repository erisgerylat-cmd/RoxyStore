# 🚀 快速开始指南

## 立即开始 3 步骤

### 步骤 1: 查看最新文档

```bash
# 阅读更新后的开发计划 (v2.0)
cat IMPLEMENTATION_GUIDE_V2.md

# 查看详细开发计划
cat docs/implementation/DEVELOPMENT_PLAN_V2.md
```

### 步骤 2: 初始化项目

```bash
# 运行初始化脚本
chmod +x init-project.sh
./init-project.sh
```

### 步骤 3: 启动开发环境

```bash
# 启动基础设施
cd infra
docker-compose up -d

# 等待服务启动
sleep 10

# 验证服务
docker ps
```

---

## 📋 核心变更总结 (v2.0)

### 重要！必读变更

| 项目 | v1.0 | v2.0 ✅ |
|------|------|---------|
| 表名 | `role_packages` | `character_packages` |
| 包标识 | `manifest.slug` | `manifest.name` |
| 契约源 | RoxyStore 定义 | RoxyCode 生成 |
| 校验 | 只 manifest | manifest + character |
| CLI 集成 | 无 | 完整 API + SHA-256 |

### 关键文档

1. **[IMPLEMENTATION_GUIDE_V2.md](IMPLEMENTATION_GUIDE_V2.md)** - 主实施指南 ⭐
2. **[DEVELOPMENT_PLAN_V2.md](docs/implementation/DEVELOPMENT_PLAN_V2.md)** - 详细开发计划 ⭐
3. **[database-design-v2.md](docs/architecture/database-design-v2.md)** - 数据库设计
4. **[contract-alignment.md](docs/architecture/contract-alignment.md)** - 契约对齐策略
5. **[cli-integration.md](docs/architecture/cli-integration.md)** - CLI 集成规范
6. **[upload-parser-v2.md](docs/implementation/modules/upload-parser-v2.md)** - 上传解析实现

---

## 🎯 下一步操作清单

### 立即行动 (今天)

- [ ] 阅读 IMPLEMENTATION_GUIDE_V2.md
- [ ] 阅读 DEVELOPMENT_PLAN_V2.md  
- [ ] 运行 `./init-project.sh`
- [ ] 启动 Docker Compose

### 本周任务 (Week 1)

- [ ] 从 RoxyCode 生成 JSON Schema
- [ ] 创建后端 Maven 项目
- [ ] 创建前端 Vue 3 项目
- [ ] 创建第一个 Flyway 迁移脚本
- [ ] 实现健康检查接口

### 阶段 1 (Week 2)

- [ ] 完成契约同步机制
- [ ] 完成数据库迁移
- [ ] 实现 JSON Schema 校验
- [ ] 编写契约测试

---

## ⚠️ 重要注意事项

### 1. RoxyCode 是事实源

**绝对不要**:
- ❌ 在 RoxyStore 独立定义 schema
- ❌ 要求 RoxyCode 适配 RoxyStore 的定义
- ❌ 使用 `manifest.slug`

**正确做法**:
- ✅ 从 RoxyCode 生成或复制 JSON Schema
- ✅ 使用 `manifest.name` 作为包名
- ✅ CI 检查 schema 一致性

### 2. 命名规范

```java
// ✅ 正确
@Entity
@Table(name = "character_packages")
public class CharacterPackage {
    private String name;  // = manifest.name
}

// ❌ 错误
@Entity
@Table(name = "role_packages")
public class RolePackage {
    private String slug;  // manifest 中无此字段
}
```

### 3. 双重校验

商城校验 ≠ CLI 信任

```
商城上传:
  ManifestSchema + CharacterSchema
  路径安全 + 扩展名白名单
  安全扫描 + 徽章生成
      ↓
CLI 下载:
  SHA-256 强制校验
  本地再次 Schema 校验
  本地路径安全扫描
  风险二次确认
```

---

## 📞 需要帮助?

### 问题排查

**Q: init-project.sh 失败**
```bash
# 检查执行权限
chmod +x init-project.sh

# 手动创建目录
mkdir -p backend/src/main/java/com/roxy/store
mkdir -p frontend/src
mkdir -p contracts/schemas
```

**Q: Docker Compose 启动失败**
```bash
# 检查端口占用
netstat -an | grep 3306
netstat -an | grep 6379
netstat -an | grep 9000

# 停止占用端口的服务
```

**Q: 找不到最新文档**
```bash
# 列出所有文档
find docs -name "*.md" -type f

# v2.0 文档
ls -l IMPLEMENTATION_GUIDE_V2.md
ls -l docs/implementation/DEVELOPMENT_PLAN_V2.md
```

### 联系方式

- 📧 GitHub Issues: https://github.com/roxycode/marketplace/issues
- 💬 讨论区: https://github.com/roxycode/marketplace/discussions

---

## ✅ 验收标准

完成以下检查后，可进入阶段 1 开发：

- [ ] 文档已全部阅读
- [ ] 项目目录结构已创建
- [ ] Docker Compose 成功启动
- [ ] MySQL 可连接
- [ ] Redis 可连接
- [ ] MinIO 可访问
- [ ] 理解契约对齐策略
- [ ] 理解 character_packages vs role_packages
- [ ] 理解双重校验机制

---

**准备好了吗？开始构建 RoxyCode 角色商城！🚀**
