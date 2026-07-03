# 🚀 阶段 0 完成 - 启动指南

## ✅ 已完成的工作

### 后端 (Spring Boot 3 + Java 17)
- ✅ `backend/pom.xml` - Maven 项目配置
- ✅ `RoxyStoreApplication.java` - 主应用类
- ✅ `application.yml` / `application-dev.yml` - 配置文件
- ✅ `SecurityConfig.java` - 临时安全配置
- ✅ `HealthController.java` - 健康检查接口
- ✅ `ApiResponse.java` - 统一响应格式

### 前端 (Vue 3 + TypeScript)
- ✅ `package.json` - NPM 项目配置
- ✅ `vite.config.ts` - Vite 构建配置
- ✅ `tsconfig.json` - TypeScript 配置
- ✅ `main.ts` - 主入口
- ✅ `App.vue` - 根组件
- ✅ `router/index.ts` - 路由配置
- ✅ `views/Home.vue` - 首页组件
- ✅ `api/http.ts` - HTTP 客户端
- ✅ `api/health.ts` - 健康检查 API

### 基础设施 (Docker Compose)
- ✅ `docker-compose.yml` - MySQL + Redis + MinIO
- ✅ `mysql/init.sql` - 数据库初始化脚本

---

## 🎯 启动步骤

### 1. 启动基础设施

```bash
cd infra
docker-compose up -d
```

**验证服务**:
```bash
# 查看容器状态
docker ps

# 应该看到 3 个容器运行中:
# - roxystore-mysql
# - roxystore-redis
# - roxystore-minio
```

**访问服务**:
- MySQL: `localhost:3306` (用户: roxystore, 密码: roxystore_dev_pass)
- Redis: `localhost:6379`
- MinIO Console: http://localhost:9001 (用户: minioadmin, 密码: minioadmin)

### 2. 启动后端

```bash
cd backend

# 首次运行 - 下载依赖
mvn clean install

# 启动开发服务器
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**验证后端**:
```bash
# 健康检查
curl http://localhost:8080/api/health

# 预期响应:
# {
#   "code": 200,
#   "message": "success",
#   "data": {
#     "status": "UP",
#     "service": "roxystore-backend",
#     "version": "0.1.0"
#   }
# }
```

**访问 API 文档**:
- Swagger UI: http://localhost:8080/api/swagger-ui.html

### 3. 启动前端

```bash
cd frontend

# 安装依赖
npm install

# 启动开发服务器
npm run dev
```

**访问前端**:
- 前端首页: http://localhost:5173

---

## ✅ 验收标准

### 后端验收
- [ ] Maven 依赖下载成功
- [ ] 后端服务启动无错误
- [ ] 健康检查接口返回 200
- [ ] Swagger UI 可访问
- [ ] 日志显示连接到 MySQL 成功

### 前端验收
- [ ] NPM 依赖安装成功
- [ ] 前端服务启动无错误
- [ ] 浏览器打开首页正常显示
- [ ] 首页显示系统状态为 "UP"
- [ ] 无 console 错误

### 基础设施验收
- [ ] Docker 容器全部运行中
- [ ] MySQL 可连接
- [ ] Redis 可连接
- [ ] MinIO Console 可访问

---

## 🔧 故障排查

### MySQL 连接失败

**症状**: 后端日志显示 "Connection refused"

**解决**:
```bash
# 检查 MySQL 容器状态
docker logs roxystore-mysql

# 重启 MySQL
docker-compose restart mysql

# 等待 MySQL 完全启动 (约 30 秒)
```

### Redis 连接失败

**症状**: 后端日志显示 Redis 错误

**解决**:
```bash
# 检查 Redis 容器状态
docker logs roxystore-redis

# 测试连接
docker exec -it roxystore-redis redis-cli ping
# 应返回: PONG
```

### 前端代理失败

**症状**: 前端无法调用后端 API

**解决**:
1. 确保后端已启动在 8080 端口
2. 检查 `vite.config.ts` 中的 proxy 配置
3. 重启前端开发服务器

### 端口被占用

**症状**: "Address already in use"

**解决**:
```bash
# Windows 查看端口占用
netstat -ano | findstr :8080
netstat -ano | findstr :5173
netstat -ano | findstr :3306

# 停止占用端口的进程或更换端口
```

---

## 📊 项目结构

```
RoxyStore/
├── backend/                    # Spring Boot 后端
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/roxy/store/
│   │   │   │   ├── RoxyStoreApplication.java
│   │   │   │   └── common/
│   │   │   │       ├── config/SecurityConfig.java
│   │   │   │       ├── controller/HealthController.java
│   │   │   │       └── response/ApiResponse.java
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── application-dev.yml
│   │   └── test/
│   └── pom.xml
│
├── frontend/                   # Vue 3 前端
│   ├── src/
│   │   ├── api/
│   │   │   ├── http.ts
│   │   │   └── health.ts
│   │   ├── router/
│   │   │   └── index.ts
│   │   ├── views/
│   │   │   └── Home.vue
│   │   ├── App.vue
│   │   └── main.ts
│   ├── index.html
│   ├── vite.config.ts
│   ├── tsconfig.json
│   └── package.json
│
├── infra/                      # 基础设施
│   ├── docker-compose.yml
│   └── mysql/
│       └── init.sql
│
├── .gitignore
└── STARTUP_GUIDE_PHASE0.md     # 本文件
```

---

## 🎉 完成标志

当你看到以下内容时，说明阶段 0 已成功完成：

1. **后端控制台**显示:
   ```
   Started RoxyStoreApplication in X.XXX seconds
   ```

2. **前端浏览器**显示:
   - 首页加载成功
   - 系统状态显示 "UP"
   - 服务名称: "roxystore-backend"
   - 版本: "0.1.0"

3. **Docker 容器**全部健康:
   ```bash
   docker ps
   # 显示 3 个容器状态为 "Up"
   ```

---

## 📖 下一步

阶段 0 完成后，进入 **阶段 1: 契约与数据库**

主要任务:
1. 从 RoxyCode 生成 JSON Schema
2. 创建 Flyway 数据库迁移脚本
3. 创建核心表 (character_packages, character_package_versions)
4. 实现 JSON Schema 校验器
5. 前端生成 TypeScript 类型

详见: `docs/implementation/DEVELOPMENT_PLAN_V2.md`

---

**状态**: ✅ 阶段 0 完成  
**创建时间**: 2026-07-03  
**验证**: 前后端可启动，基础设施运行正常
