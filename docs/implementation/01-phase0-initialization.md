# 阶段 0: 项目初始化

## 目标

建立可运行的前后端骨架和本地开发环境。

**预计时间**: 3-5 天  
**前置条件**: 无  
**输出**: 可启动的前后端应用 + 本地基础设施

## 任务清单

### 0.1 创建项目目录结构

```bash
# 在 D:\Programing\RoxyStore 下创建
mkdir -p backend/src/main/java/com/roxy/store
mkdir -p backend/src/main/resources/db/migration
mkdir -p backend/src/test/java/com/roxy/store
mkdir -p frontend/src/{api,components,views,stores,router,types}
mkdir -p contracts/schemas
mkdir -p contracts/openapi
mkdir -p contracts/examples
mkdir -p infra/{docker,nginx,minio}
mkdir -p docs/{api,architecture,implementation}
```

### 0.2 后端 Spring Boot 初始化

#### 创建 pom.xml

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.5</version>
        <relativePath/>
    </parent>

    <groupId>com.roxy</groupId>
    <artifactId>roxystore-backend</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <name>RoxyStore Backend</name>
    <description>RoxyCode 角色商城后端</description>

    <properties>
        <java.version>17</java.version>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <!-- Spring Boot Web -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <!-- Spring Boot Validation -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- Spring Boot Security -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>

        <!-- Spring Boot Data JPA -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>

        <!-- Spring Boot Redis -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>

        <!-- MySQL Driver -->
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>

        <!-- Flyway -->
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-mysql</artifactId>
        </dependency>

        <!-- MinIO -->
        <dependency>
            <groupId>io.minio</groupId>
            <artifactId>minio</artifactId>
            <version>8.5.9</version>
        </dependency>

        <!-- JSON Schema Validator -->
        <dependency>
            <groupId>com.networknt</groupId>
            <artifactId>json-schema-validator</artifactId>
            <version>1.4.0</version>
        </dependency>

        <!-- JWT -->
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
            <version>0.12.5</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
            <version>0.12.5</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
            <version>0.12.5</version>
            <scope>runtime</scope>
        </dependency>

        <!-- OpenAPI Documentation -->
        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
            <version>2.5.0</version>
        </dependency>

        <!-- Lombok -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>

        <!-- Spring Boot Actuator -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-actuator</artifactId>
        </dependency>

        <!-- Test -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>testcontainers</artifactId>
            <version>1.19.8</version>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>mysql</artifactId>
            <version>1.19.8</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

#### 创建主应用类

```java
// backend/src/main/java/com/roxy/store/RoxyStoreApplication.java
package com.roxy.store;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RoxyStoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(RoxyStoreApplication.class, args);
    }
}
```

#### 创建配置文件

```yaml
# backend/src/main/resources/application.yml
spring:
  application:
    name: roxystore
  profiles:
    active: dev

server:
  port: 8080
  servlet:
    context-path: /api

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: always

springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
```

```yaml
# backend/src/main/resources/application-dev.yml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/roxystore?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=UTC
    username: roxystore
    password: roxystore_dev_pass
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: true
    properties:
      hibernate:
        format_sql: true
        dialect: org.hibernate.dialect.MySQL8Dialect
  
  flyway:
    enabled: true
    baseline-on-migrate: true
    locations: classpath:db/migration
  
  data:
    redis:
      host: localhost
      port: 6379
      database: 0

minio:
  endpoint: http://localhost:9000
  access-key: minioadmin
  secret-key: minioadmin
  bucket:
    temp: roxystore-temp
    private: roxystore-private
    public: roxystore-public

jwt:
  secret: your-256-bit-secret-key-change-in-production-please
  access-token-ttl: 1800000  # 30 minutes
  refresh-token-ttl: 604800000  # 7 days

upload:
  max-file-size: 20971520  # 20MB
  max-request-size: 20971520
  allowed-extensions: .roxychar

logging:
  level:
    com.roxy.store: DEBUG
    org.springframework.security: DEBUG
```

### 0.3 前端 Vue 3 初始化

#### 创建 package.json

```json
{
  "name": "roxystore-frontend",
  "version": "0.1.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "vue-tsc && vite build",
    "preview": "vite preview",
    "lint": "eslint . --ext .vue,.js,.jsx,.cjs,.mjs,.ts,.tsx,.cts,.mts --fix --ignore-path .gitignore",
    "test": "vitest"
  },
  "dependencies": {
    "vue": "^3.4.27",
    "vue-router": "^4.3.2",
    "pinia": "^2.1.7",
    "axios": "^1.7.2",
    "element-plus": "^2.7.4",
    "@element-plus/icons-vue": "^2.3.1",
    "xterm": "^5.3.0",
    "xterm-addon-fit": "^0.8.0",
    "markdown-it": "^14.1.0"
  },
  "devDependencies": {
    "@vitejs/plugin-vue": "^5.0.5",
    "@vue/eslint-config-typescript": "^13.0.0",
    "typescript": "~5.4.5",
    "vite": "^5.2.12",
    "vue-tsc": "^2.0.19",
    "vitest": "^1.6.0",
    "eslint": "^8.57.0",
    "eslint-plugin-vue": "^9.26.0",
    "@types/node": "^20.12.12",
    "unplugin-auto-import": "^0.17.6",
    "unplugin-vue-components": "^0.27.0"
  }
}
```

#### 创建 vite.config.ts

```typescript
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

export default defineConfig({
  plugins: [
    vue(),
    AutoImport({
      resolvers: [ElementPlusResolver()],
      imports: ['vue', 'vue-router', 'pinia'],
      dts: 'src/auto-imports.d.ts',
    }),
    Components({
      resolvers: [ElementPlusResolver()],
      dts: 'src/components.d.ts',
    }),
  ],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
```

#### 创建 tsconfig.json

```json
{
  "compilerOptions": {
    "target": "ES2020",
    "useDefineForClassFields": true,
    "module": "ESNext",
    "lib": ["ES2020", "DOM", "DOM.Iterable"],
    "skipLibCheck": true,

    "moduleResolution": "bundler",
    "allowImportingTsExtensions": true,
    "resolveJsonModule": true,
    "isolatedModules": true,
    "noEmit": true,
    "jsx": "preserve",

    "strict": true,
    "noUnusedLocals": true,
    "noUnusedParameters": true,
    "noFallthroughCasesInSwitch": true,

    "baseUrl": ".",
    "paths": {
      "@/*": ["src/*"]
    }
  },
  "include": ["src/**/*.ts", "src/**/*.d.ts", "src/**/*.tsx", "src/**/*.vue"],
  "references": [{ "path": "./tsconfig.node.json" }]
}
```

#### 创建基础文件

```typescript
// frontend/src/main.ts
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'

const app = createApp(App)

app.use(createPinia())
app.use(router)
app.use(ElementPlus)

app.mount('#app')
```

```vue
<!-- frontend/src/App.vue -->
<template>
  <div id="app">
    <router-view />
  </div>
</template>

<script setup lang="ts">
// App root
</script>

<style scoped>
#app {
  width: 100%;
  height: 100vh;
}
</style>
```

```typescript
// frontend/src/router/index.ts
import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: () => import('@/views/Home.vue'),
    },
  ],
})

export default router
```

```vue
<!-- frontend/src/views/Home.vue -->
<template>
  <div class="home">
    <h1>RoxyCode 角色商城</h1>
    <p>欢迎来到 AI 编程人格市场</p>
  </div>
</template>

<script setup lang="ts">
// Home page
</script>

<style scoped>
.home {
  padding: 2rem;
  text-align: center;
}
</style>
```

```html
<!-- frontend/index.html -->
<!DOCTYPE html>
<html lang="zh-CN">
  <head>
    <meta charset="UTF-8">
    <link rel="icon" href="/favicon.ico">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>RoxyCode 角色商城</title>
  </head>
  <body>
    <div id="app"></div>
    <script type="module" src="/src/main.ts"></script>
  </body>
</html>
```

### 0.4 Docker Compose 基础设施

```yaml
# infra/docker-compose.yml
version: '3.8'

services:
  mysql:
    image: mysql:8.0
    container_name: roxystore-mysql
    environment:
      MYSQL_ROOT_PASSWORD: rootpass
      MYSQL_DATABASE: roxystore
      MYSQL_USER: roxystore
      MYSQL_PASSWORD: roxystore_dev_pass
    ports:
      - "3306:3306"
    volumes:
      - mysql-data:/var/lib/mysql
      - ./mysql/init.sql:/docker-entrypoint-initdb.d/init.sql
    command: --character-set-server=utf8mb4 --collation-server=utf8mb4_unicode_ci

  redis:
    image: redis:7-alpine
    container_name: roxystore-redis
    ports:
      - "6379:6379"
    volumes:
      - redis-data:/data
    command: redis-server --appendonly yes

  minio:
    image: minio/minio:latest
    container_name: roxystore-minio
    environment:
      MINIO_ROOT_USER: minioadmin
      MINIO_ROOT_PASSWORD: minioadmin
    ports:
      - "9000:9000"
      - "9001:9001"
    volumes:
      - minio-data:/data
    command: server /data --console-address ":9001"
    healthcheck:
      test: ["CMD", "curl", "-f", "http://localhost:9000/minio/health/live"]
      interval: 30s
      timeout: 20s
      retries: 3

  minio-init:
    image: minio/mc:latest
    container_name: roxystore-minio-init
    depends_on:
      - minio
    entrypoint: >
      /bin/sh -c "
      sleep 5;
      /usr/bin/mc alias set myminio http://minio:9000 minioadmin minioadmin;
      /usr/bin/mc mb myminio/roxystore-temp --ignore-existing;
      /usr/bin/mc mb myminio/roxystore-private --ignore-existing;
      /usr/bin/mc mb myminio/roxystore-public --ignore-existing;
      /usr/bin/mc anonymous set download myminio/roxystore-public;
      exit 0;
      "

volumes:
  mysql-data:
  redis-data:
  minio-data:
```

```sql
-- infra/mysql/init.sql
CREATE DATABASE IF NOT EXISTS roxystore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE roxystore;

-- 基础健康检查表
CREATE TABLE IF NOT EXISTS health_check (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    checked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;
```

### 0.5 创建基础代码结构

#### 后端统一响应

```java
// backend/src/main/java/com/roxy/store/common/response/ApiResponse.java
package com.roxy.store.common.response;

import lombok.Data;
import java.time.Instant;

@Data
public class ApiResponse<T> {
    private int code;
    private String message;
    private T data;
    private long timestamp;

    private ApiResponse(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = Instant.now().toEpochMilli();
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(200, "success", data);
    }

    public static <T> ApiResponse<T> success() {
        return success(null);
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }

    public static <T> ApiResponse<T> error(String message) {
        return error(500, message);
    }
}
```

#### 健康检查接口

```java
// backend/src/main/java/com/roxy/store/common/controller/HealthController.java
package com.roxy.store.common.controller;

import com.roxy.store.common.response.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/health")
public class HealthController {

    @GetMapping
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "roxystore-backend");
        health.put("version", "0.1.0");
        return ApiResponse.success(health);
    }
}
```

#### 前端 API 客户端

```typescript
// frontend/src/api/http.ts
import axios, { type AxiosInstance, type AxiosRequestConfig, type AxiosResponse } from 'axios'

const http: AxiosInstance = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
})

// 请求拦截器
http.interceptors.request.use(
  (config) => {
    // 后续添加 token
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器
http.interceptors.response.use(
  (response: AxiosResponse) => {
    const { data } = response
    if (data.code === 200) {
      return data.data
    }
    return Promise.reject(new Error(data.message || 'Error'))
  },
  (error) => {
    return Promise.reject(error)
  }
)

export default http
```

### 0.6 Git 初始化

```bash
# 创建 .gitignore
cat > .gitignore << 'EOF'
# IDE
.idea/
.vscode/
*.iml

# Maven
backend/target/
backend/.mvn/

# Node
frontend/node_modules/
frontend/dist/
frontend/.DS_Store

# Logs
*.log

# OS
.DS_Store
Thumbs.db

# Env
.env
.env.local

# Docker
docker-compose.override.yml
EOF

# 初始化 Git
git init
git add .
git commit -m "Initial commit: project structure"
```

## 验收标准

### ✅ 后端启动成功

```bash
cd backend
mvn spring-boot:run
```

访问: http://localhost:8080/api/health  
预期响应:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "status": "UP",
    "service": "roxystore-backend",
    "version": "0.1.0"
  },
  "timestamp": 1234567890
}
```

### ✅ 前端启动成功

```bash
cd frontend
npm install
npm run dev
```

访问: http://localhost:5173  
预期: 显示"RoxyCode 角色商城"欢迎页

### ✅ Docker 基础设施运行

```bash
cd infra
docker-compose up -d
```

验证:
```bash
# MySQL
docker exec -it roxystore-mysql mysql -uroxystore -proxystore_dev_pass -e "SELECT 1"

# Redis
docker exec -it roxystore-redis redis-cli ping

# MinIO
curl http://localhost:9000/minio/health/live
```

### ✅ OpenAPI 文档可访问

访问: http://localhost:8080/api/swagger-ui.html  
预期: 显示 Swagger UI

## 常见问题

### Q1: Maven 依赖下载慢
**A**: 配置国内镜像源 (阿里云/腾讯云)

### Q2: Docker 容器无法启动
**A**: 检查端口占用，确保 3306/6379/9000 端口未被占用

### Q3: 前端代理不工作
**A**: 检查 vite.config.ts 中的 proxy 配置，确保后端已启动

## 下一步

完成阶段 0 后，进入 [阶段 1: 契约与数据库](./02-phase1-contracts-database.md)
