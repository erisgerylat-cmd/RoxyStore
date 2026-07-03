# RoxyCode 角色商城 - 完整实施指南

## 📋 快速导航

- **总览**: [实施计划概览](docs/implementation/00-overview.md)
- **阶段 0**: [项目初始化](docs/implementation/01-phase0-initialization.md)  
- **核心模块**: [上传解析](docs/implementation/modules/upload-parser.md) | [安全扫描](docs/implementation/modules/security-scanner.md)
- **架构**: [数据库设计](docs/architecture/database-design.md)

---

## 🎯 项目目标

构建一个安全、可靠的 AI 编程角色包交易平台，实现：
- ✅ 安全的角色包上传、解析、扫描
- ✅ 人工审核流程
- ✅ 商城浏览、搜索、下载
- ✅ 基于行为的推荐系统
- ✅ 实时预览功能

**交付周期**: 4-6 周 (MVP)

---

## 🏗️ 技术架构

### 技术栈
- **后端**: Spring Boot 3 + Java 17 + MySQL 8 + Redis 7 + MinIO
- **前端**: Vue 3 + TypeScript + Vite + Element Plus
- **契约**: JSON Schema (单一事实源)

### 核心差异化
- **行为画像卡** ⭐: 按解释风格、风险偏好筛选角色
- **实时预览** ⭐: 网页模拟终端，预览配色和交互  
- **安全徽章** ⭐: 透明化展示角色包风险等级

---

## 🚀 快速开始

### 1. 环境准备
```bash
java -version    # 需要 17+
node -v          # 需要 18+
docker -v        # 需要 20+
mvn -v           # 需要 3.9+
```

### 2. 启动基础设施
```bash
cd infra
docker-compose up -d
```

### 3. 启动后端
```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

访问: http://localhost:8080/api/health

### 4. 启动前端
```bash
cd frontend
npm install
npm run dev
```

访问: http://localhost:5173

---

## 📅 实施路线图

| 阶段 | 任务 | 时间 | 状态 |
|------|------|------|------|
| 阶段 0 | 项目初始化 | 3-5天 | ⬜ |
| 阶段 1 | 契约与数据库 | 3-4天 | ⬜ |
| 阶段 2 | 认证鉴权 | 4-5天 | ⬜ |
| 阶段 3 | 角色包上传解析 ⭐ | 5-7天 | ⬜ |
| 阶段 4 | 安全扫描 ⭐ | 4-6天 | ⬜ |
| 阶段 5 | 审核工作台 | 5-7天 | ⬜ |
| 阶段 6 | 发布与下载 | 4-5天 | ⬜ |
| 阶段 7 | 行为画像 | 3-4天 | ⬜ |
| 阶段 8 | 实时预览 ⭐ | 3-4天 | ⬜ |
| 阶段 9 | 测试与加固 | 5-7天 | ⬜ |
| 阶段 10 | 部署 | 2-3天 | ⬜ |

**总计**: 41-53 天 (~6-8 周)

---

## 🔐 安全设计

### 关键安全特性

#### 1. Zip Slip 防护
```java
Path resolved = targetDir.resolve(entryName).normalize();
if (!resolved.startsWith(targetDir)) {
    throw new SecurityException("路径穿越攻击");
}
```

#### 2. 预签名下载 URL
```java
String url = storageService.presignedGetUrl(
    objectKey, 
    Duration.ofMinutes(5)  // 5分钟有效期
);
```

#### 3. 安全扫描徽章
- 🟢 纯净角色: 无 hooks/无可执行文件
- 🟡 含工作流: 有 workflows
- 🟠 含 Hooks: 有 hooks 但无命令执行
- 🔴 含命令执行: hooks 中有 shell 命令
- ✅ 官方认证: 已审核通过

### 安全检查清单
- ✅ Zip Slip 防护
- ✅ 文件大小限制 (20MB)
- ✅ 扩展名白名单
- ✅ 可执行文件检测
- ✅ JWT + RBAC
- ✅ 预签名 URL
- ✅ 下载限流
- ✅ 审计日志

---

## 📊 核心模块

### 1. 角色包上传解析

**流程**:
```
用户上传 → 前端校验 → 安全解压 → Schema 校验 
→ 元数据提取 → MinIO 存储 → 触发扫描
```

**关键实现**: [上传解析模块文档](docs/implementation/modules/upload-parser.md)

### 2. 安全扫描

**扫描规则分级**:
- 🔴 Blocker: 阻断发布
- 🟠 High: 警告但可审核
- 🟡 Medium: 提示
- 🟢 Low: 建议

**关键实现**: [安全扫描模块文档](docs/implementation/modules/security-scanner.md)

### 3. JSON Schema 契约

**单一事实源**:
```
contracts/schemas/*.schema.json
    ↓
后端: networknt/json-schema-validator 校验
前端: json-schema-to-typescript 生成类型
CLI: 同一份 schema 校验
```

---

## 🧪 测试策略

### 单元测试
```java
@Test
void shouldRejectZipSlipAttack() {
    Path maliciousZip = createMaliciousZip("../../etc/passwd");
    assertThrows(BusinessException.class, () -> {
        SafeZipExtractor.extract(maliciousZip);
    });
}
```

### 集成测试
```java
@SpringBootTest
@Testcontainers
class PackageUploadIntegrationTest {
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");
}
```

### 契约测试
- Schema 与示例数据一致性
- API 响应符合 OpenAPI
- 前端类型与 schema 一致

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
  
  frontend:
    image: roxystore-frontend:latest
    ports:
      - "80:80"
```

### Nginx

```nginx
server {
    listen 80;
    location / {
        root /var/www/roxystore;
        try_files $uri /index.html;
    }
    location /api/ {
        proxy_pass http://backend:8080;
        client_max_body_size 20M;
    }
}
```

---

## ❓ FAQ

**Q: 为什么不用微服务？**  
A: MVP 阶段避免分布式复杂度，模块化单体更快交付。

**Q: 如何保证 CLI 和商城 schema 一致？**  
A: JSON Schema 作为单一事实源，双方加载同一份文件。

**Q: Hooks 如何安全处理？**  
A: MVP 不执行 hooks，只做静态展示和风险标记。

**Q: 下载链接会被盗用吗？**  
A: 使用预签名 URL，60 秒有效期，过期自动失效。

---

## 📚 文档索引

### 实施计划
- [00-总览](docs/implementation/00-overview.md)
- [01-阶段0:项目初始化](docs/implementation/01-phase0-initialization.md)

### 核心模块
- [上传解析模块](docs/implementation/modules/upload-parser.md)
- [安全扫描模块](docs/implementation/modules/security-scanner.md)

### 架构设计
- [数据库设计](docs/architecture/database-design.md)

---

## 🎯 下一步行动

1. ✅ 阅读本实施指南
2. ⬜ 阅读 [阶段 0: 项目初始化](docs/implementation/01-phase0-initialization.md)
3. ⬜ 执行项目初始化脚本
4. ⬜ 启动本地开发环境
5. ⬜ 创建第一个 JSON Schema
6. ⬜ 开始编码！

---

**让我们开始构建 RoxyCode 角色商城吧！🚀**
