# RoxyCode 角色商城 - 实施计划概览

## 文档版本
- 版本: v2.0
- 日期: 2026-07-03
- 更新说明: 对齐 RoxyCode 当前实现，修正命名、契约管理、数据库结构、安全扫描范围
- 关联文档: PRD v1.0, [数据库设计 v2](../architecture/database-design-v2.md), [契约对齐文档](../architecture/contract-alignment.md), [CLI 集成文档](../architecture/cli-integration.md)

## 项目目标

构建一个面向 RoxyCode 用户的角色包交易平台，实现：
1. 安全的角色包上传、解析、扫描
2. 人工审核流程
3. 商城浏览、搜索、下载
4. 基于行为的推荐系统
5. 实时预览功能

## 技术架构

### 架构风格
- **模块化单体 (Modular Monolith)**: MVP 阶段避免微服务复杂度
- **前后端分离**: Vue 3 SPA + RESTful API
- **契约优先**: JSON Schema 作为角色包格式的单一事实源

### 核心技术栈
- 后端: Spring Boot 3 + Java 17 + MySQL + Redis + MinIO
- 前端: Vue 3 + TypeScript + Vite + Element Plus
- 契约: JSON Schema + OpenAPI
- 部署: Docker + Nginx

## 实施时间表

总计：**4-6 周 (30-42 天)**

### 第 1 周: 基础设施与契约
- 阶段 0: 项目初始化 (3-5 天)
- 阶段 1: 契约与数据库 (3-4 天)

### 第 2 周: 核心认证与上传
- 阶段 2: 认证鉴权 (4-5 天)
- 阶段 3: 角色包上传解析 (开始)

### 第 3 周: 上传与扫描
- 阶段 3: 角色包上传解析 (完成，5-7 天)
- 阶段 4: 安全扫描 (4-6 天)

### 第 4 周: 审核与发布
- 阶段 5: 审核工作台 (5-7 天)
- 阶段 6: 发布与下载 (开始)

### 第 5 周: 商城功能
- 阶段 6: 发布与下载 (完成，4-5 天)
- 阶段 7: 行为画像 (3-4 天)
- 阶段 8: 实时预览 (3-4 天)

### 第 6 周: 测试与部署
- 阶段 9: 测试与加固 (5-7 天)
- 阶段 10: 部署 (2-3 天)

## 关键里程碑

### M1: 基础可运行 (第 1 周结束)
- ✓ 前后端启动
- ✓ 数据库迁移成功
- ✓ 登录注册可用

### M2: 上传可用 (第 2 周结束)
- ✓ 合法包可上传
- ✓ 非法包被拒绝
- ✓ Schema 校验生效

### M3: 扫描可用 (第 3 周结束)
- ✓ 扫描报告生成
- ✓ 安全徽章展示
- ✓ 风险阻断机制

### M4: 审核发布 (第 4 周结束)
- ✓ 审核流程完整
- ✓ 发布上架
- ✓ 商城可展示

### M5: 下载搜索 (第 5 周结束)
- ✓ 搜索筛选
- ✓ 下载 URL 生成
- ✓ 行为记录

### M6: MVP 完整 (第 6 周结束)
- ✓ 全流程 E2E 测试
- ✓ 安全测试通过
- ✓ 可部署到生产

## 核心差异化功能

### 1. 行为画像卡 ★
用户可以根据"想要话少干活快的搭档"还是"想要耐心教学的老师"来选角色。

**技术实现**:
- 从 character.json 的 behavior 字段渲染
- 支持按 explanationStyle/riskPreference 筛选
- MySQL JSON 字段存储 + JSON_EXTRACT 查询

### 2. 实时预览 ★
在网页无需安装即可预览终端效果。

**技术实现**:
- Xterm.js 模拟终端
- 用 character.json 数据驱动动画
- 渲染配色、状态栏、台词、小伙伴

### 3. 安全徽章 ★
透明化展示角色包风险。

**技术实现**:
- 自动扫描生成徽章
- 🟢 纯净角色 / 🟡 含工作流 / 🟠 含 Hooks / 🔴 含命令执行
- 安装时对高危包强制二次确认

## 关键技术方案

### JSON Schema 单一事实源
```
contracts/schemas/*.schema.json
    ↓
后端: networknt/json-schema-validator 校验
前端: json-schema-to-typescript 生成类型
CLI: 同一份 schema 校验
    ↓
契约测试确保一致性
```

### Zip Slip 防护
```java
Path resolved = targetDir.resolve(entryName).normalize();
if (!resolved.startsWith(targetDir)) {
    throw new SecurityException("路径穿越攻击");
}
```

### 预签名下载 URL
```
用户请求下载
  → 后端校验权限和状态
  → 生成 MinIO 预签名 URL (60秒有效)
  → 记录下载事件
  → 返回临时 URL
  → 用户直连 CDN 下载
```

### 状态机设计
```
DRAFT → UPLOADED → PARSING → SCANNING 
  → PENDING_REVIEW → APPROVED → PUBLISHED
```

## MVP 范围

### 必须包含 ✓
- 用户注册登录
- 角色包上传解析
- JSON Schema 校验
- Zip Slip 防护
- 静态安全扫描
- 审核工作台
- 发布上架
- 商城搜索
- 包详情
- 短期下载 URL
- 基础 RBAC
- 基础限流
- 审计日志

### 可暂缓 ⏸
- 复杂推荐算法
- 付费交易
- Elasticsearch
- 消息队列
- 在线编辑
- 多租户
- 多区域存储

## 风险与应对

| 风险 | 影响 | 应对措施 |
|------|------|----------|
| Schema 双端不一致 | 上传能过但 CLI 装不了 | JSON Schema 单一事实源 + 契约测试 |
| Zip 安全漏洞 | 服务器被攻击 | Zip Slip 防护 + 恶意包测试覆盖 |
| Hooks 远程执行 | 用户设备被控制 | MVP 不执行 hooks + 透明化展示 |
| 下载链接泄露 | 带宽被盗刷 | 短期预签名 URL + 限流 |
| 审核状态并发 | 数据不一致 | 事务 + 乐观锁 + 状态机校验 |

## 团队分工建议

### 后端开发 (2人)
- 开发者 A: 认证、上传、扫描
- 开发者 B: 审核、搜索、推荐

### 前端开发 (1-2人)
- 开发者 C: 商城页面、上传页面
- 开发者 D: 审核工作台、预览组件

### 全栈/架构 (1人)
- 负责契约设计、架构决策、测试策略

## 下一步行动

1. ✅ 阅读本实施计划
2. ⬜ 执行阶段 0: 项目初始化
3. ⬜ 编写第一个 JSON Schema
4. ⬜ 创建数据库迁移脚本
5. ⬜ 实现用户认证

## 相关文档

- [阶段 0: 项目初始化](./01-phase0-initialization.md)
- [阶段 1: 契约与数据库](./02-phase1-contracts-database.md)
- [核心模块: 上传解析](./modules/upload-parser.md)
- [核心模块: 安全扫描](./modules/security-scanner.md)
- [核心模块: 审核工作台](./modules/review-workbench.md)
- [数据库设计](../architecture/database-design.md)
- [API 设计](../api/api-design.md)
