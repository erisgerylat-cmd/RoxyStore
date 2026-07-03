# 数据库设计文档 v2.0

> 基于 RoxyCode 角色包规范优化，采用包-版本两层架构

## 设计原则

1. **包与版本分离**: 收藏、评分、所有权等挂在包级别；文件、扫描报告、审核记录挂在版本级别
2. **命名统一**: 使用 `character_package` 而非 `role_package`，与 RoxyCode 代码库一致
3. **契约对齐**: 字段名称直接对应 RoxyCode `manifest.json` 规范

## 核心表结构

### 1. 用户表 (users)

```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(100),
    avatar_url VARCHAR(500),
    bio VARCHAR(500),
    status ENUM('ACTIVE', 'SUSPENDED', 'DELETED') DEFAULT 'ACTIVE',
    email_verified BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 2. 角色包表 (character_packages)

**包级别信息**，对应 RoxyCode 的 `manifest.name`

```sql
CREATE TABLE character_packages (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    -- 核心标识 (对应 manifest.name)
    name VARCHAR(100) NOT NULL UNIQUE COMMENT 'manifest.name, 全局唯一包名 (kebab-case)',
    
    -- 包级别元数据
    display_name VARCHAR(100) NOT NULL COMMENT 'manifest.displayName',
    description VARCHAR(500) NOT NULL COMMENT 'manifest.description',
    
    -- 作者信息 (对应 manifest.author)
    author_name VARCHAR(100) NOT NULL COMMENT 'manifest.author.name',
    author_email VARCHAR(255) COMMENT 'manifest.author.email',
    author_url VARCHAR(500) COMMENT 'manifest.author.url',
    
    -- 仓库信息 (对应 manifest.repository)
    repository_type VARCHAR(20) COMMENT 'manifest.repository.type',
    repository_url VARCHAR(500) COMMENT 'manifest.repository.url',
    
    license VARCHAR(100) COMMENT 'manifest.license',
    
    -- 分类与标签 (对应 manifest.metadata / manifest.keywords / manifest.categories)
    character_type VARCHAR(50) COMMENT 'manifest.metadata.characterType',
    age_rating VARCHAR(20) COMMENT 'manifest.metadata.ageRating',
    keywords_json JSON COMMENT 'manifest.keywords',
    categories_json JSON COMMENT 'manifest.categories',
    tags_json JSON COMMENT 'manifest.metadata.tags',
    
    -- 所有权
    owner_id BIGINT NOT NULL,
    
    -- 最新版本引用
    latest_version_id BIGINT NULL COMMENT '指向最新已发布版本',
    
    -- 包级别状态
    status ENUM('ACTIVE', 'SUSPENDED', 'DELETED') DEFAULT 'ACTIVE',
    
    -- 统计数据
    total_downloads BIGINT DEFAULT 0,
    favorite_count INT DEFAULT 0,
    
    -- 官方认证
    is_official BOOLEAN DEFAULT FALSE COMMENT '官方认证标记',
    verified_at TIMESTAMP NULL,
    
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_name (name),
    INDEX idx_owner (owner_id),
    INDEX idx_status (status),
    INDEX idx_character_type (character_type),
    INDEX idx_downloads (total_downloads DESC),
    INDEX idx_official (is_official),
    
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (latest_version_id) REFERENCES character_package_versions(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 3. 角色包版本表 (character_package_versions)

**版本级别信息**，对应具体的 `.roxychar` 文件

```sql
CREATE TABLE character_package_versions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    -- 关联包
    package_id BIGINT NOT NULL,
    
    -- 版本号 (对应 manifest.version, SemVer)
    version VARCHAR(50) NOT NULL,
    
    -- 完整 manifest 和 character JSON 快照
    manifest_json JSON NOT NULL COMMENT '完整 manifest.json 内容',
    character_json JSON NOT NULL COMMENT '完整 character.json 内容',
    
    -- 对象存储信息
    object_key VARCHAR(500) NOT NULL COMMENT 'MinIO 对象路径',
    file_sha256 CHAR(64) NOT NULL UNIQUE COMMENT 'SHA-256 校验和',
    file_size BIGINT NOT NULL,
    
    -- 版本状态机
    status ENUM(
        'UPLOADED',           -- 文件已上传
        'PARSING',           -- 正在解析
        'PARSE_FAILED',      -- 解析失败 (不可恢复)
        'SCANNING',          -- 正在扫描
        'SCAN_FAILED',       -- 扫描失败
        'PENDING_REVIEW',    -- 等待审核
        'REVIEW_IN_PROGRESS',-- 审核中
        'REVIEW_REJECTED',   -- 审核驳回
        'APPROVED',          -- 审核通过
        'PUBLISHED',         -- 已发布
        'OFFLINE',           -- 已下架
        'DELETED'            -- 已删除
    ) DEFAULT 'UPLOADED',
    
    -- 错误信息
    error_message TEXT,
    
    -- 版本统计
    download_count INT DEFAULT 0,
    
    -- 发布时间
    published_at TIMESTAMP NULL,
    
    -- 乐观锁
    version_no INT DEFAULT 0 COMMENT '乐观锁版本号',
    
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_package_version (package_id, version),
    INDEX idx_package (package_id),
    INDEX idx_status (status),
    INDEX idx_sha256 (file_sha256),
    INDEX idx_published (published_at DESC),
    
    FOREIGN KEY (package_id) REFERENCES character_packages(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 4. 角色包文件清单表 (character_package_files)

```sql
CREATE TABLE character_package_files (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL,
    
    -- 文件路径 (包内相对路径)
    path VARCHAR(500) NOT NULL COMMENT '包内相对路径',
    
    file_type VARCHAR(50) COMMENT 'json/markdown/image/yaml/other',
    size BIGINT NOT NULL,
    sha256 CHAR(64) NOT NULL,
    
    -- 风险标记
    is_executable BOOLEAN DEFAULT FALSE,
    risk_level ENUM('SAFE', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL') DEFAULT 'SAFE',
    
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_version (version_id),
    INDEX idx_risk (risk_level),
    INDEX idx_path (path(255)),
    
    FOREIGN KEY (version_id) REFERENCES character_package_versions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 5. 安全扫描报告表 (security_scan_reports)

```sql
CREATE TABLE security_scan_reports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL UNIQUE,
    
    status ENUM('PENDING', 'SCANNING', 'COMPLETED', 'FAILED') DEFAULT 'PENDING',
    
    -- 风险评级
    risk_level ENUM('SAFE', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL') DEFAULT 'SAFE',
    score INT DEFAULT 100 COMMENT '安全评分 0-100',
    
    -- 安全徽章 (JSON array)
    badges_json JSON COMMENT '["PURE_CHARACTER", "HAS_WORKFLOWS", "HAS_HOOKS", "HAS_PROMPTS", "OFFICIAL_VERIFIED"]',
    
    -- 扫描发现 (JSON array)
    findings_json JSON COMMENT '[{"rule": "...", "severity": "...", "message": "...", "path": "..."}]',
    
    -- 扩展类型检测
    has_hooks BOOLEAN DEFAULT FALSE,
    has_workflows BOOLEAN DEFAULT FALSE,
    has_prompts BOOLEAN DEFAULT FALSE,
    has_tools BOOLEAN DEFAULT FALSE,
    
    started_at TIMESTAMP NULL,
    finished_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_version (version_id),
    INDEX idx_status (status),
    INDEX idx_risk (risk_level),
    INDEX idx_badges ((CAST(badges_json AS CHAR(255) ARRAY))),
    
    FOREIGN KEY (version_id) REFERENCES character_package_versions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 6. 审核任务表 (review_tasks)

```sql
CREATE TABLE review_tasks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL,
    
    assignee_id BIGINT NULL COMMENT '审核员',
    
    status ENUM('PENDING', 'IN_PROGRESS', 'APPROVED', 'REJECTED') DEFAULT 'PENDING',
    
    -- 审核决策
    decision ENUM('APPROVE', 'REJECT') NULL,
    reject_reason VARCHAR(50) COMMENT 'SECURITY_RISK/POLICY_VIOLATION/LOW_QUALITY/DUPLICATE/OTHER',
    reject_message TEXT,
    
    -- 审核备注
    notes TEXT,
    
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    
    INDEX idx_version (version_id),
    INDEX idx_assignee (assignee_id),
    INDEX idx_status (status),
    INDEX idx_created (created_at DESC),
    
    FOREIGN KEY (version_id) REFERENCES character_package_versions(id) ON DELETE CASCADE,
    FOREIGN KEY (assignee_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 7. 审计日志表 (audit_logs)

```sql
CREATE TABLE audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    actor_user_id BIGINT COMMENT '操作者',
    action VARCHAR(100) NOT NULL COMMENT 'PACKAGE_UPLOAD/VERSION_PUBLISH/REVIEW_APPROVE/etc.',
    
    target_type VARCHAR(50) COMMENT 'PACKAGE/VERSION/USER',
    target_id BIGINT,
    
    before_json JSON COMMENT '变更前状态',
    after_json JSON COMMENT '变更后状态',
    
    ip_address VARCHAR(45),
    user_agent VARCHAR(500),
    
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_actor (actor_user_id),
    INDEX idx_action (action),
    INDEX idx_target (target_type, target_id),
    INDEX idx_created (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 8. 用户行为事件表 (user_behavior_events)

```sql
CREATE TABLE user_behavior_events (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    user_id BIGINT COMMENT '可为空，未登录用户也可记录',
    session_id VARCHAR(64) COMMENT '会话标识',
    
    event_type VARCHAR(50) NOT NULL COMMENT 'VIEW/SEARCH/DOWNLOAD/FAVORITE/UNFAVORITE',
    
    package_id BIGINT,
    version_id BIGINT,
    
    metadata_json JSON COMMENT '事件元数据 (搜索词、筛选条件等)',
    
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user (user_id),
    INDEX idx_event (event_type),
    INDEX idx_package (package_id),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 9. 收藏表 (favorites)

```sql
CREATE TABLE favorites (
    user_id BIGINT NOT NULL,
    package_id BIGINT NOT NULL COMMENT '收藏的是包，不是版本',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    PRIMARY KEY (user_id, package_id),
    INDEX idx_user (user_id),
    INDEX idx_package (package_id),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (package_id) REFERENCES character_packages(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

### 10. 评论表 (comments) - 可选

```sql
CREATE TABLE comments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    
    package_id BIGINT NOT NULL COMMENT '评论的是包',
    user_id BIGINT NOT NULL,
    
    content TEXT NOT NULL,
    rating TINYINT COMMENT '1-5 星评分',
    
    status ENUM('VISIBLE', 'HIDDEN', 'DELETED') DEFAULT 'VISIBLE',
    
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_package (package_id),
    INDEX idx_user (user_id),
    INDEX idx_created (created_at DESC),
    
    FOREIGN KEY (package_id) REFERENCES character_packages(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

## Flyway 迁移脚本示例

### V1__init_schema.sql

```sql
-- 初始化用户表
CREATE TABLE users (...);

-- 初始化角色包表
CREATE TABLE character_packages (...);

-- 初始化角色包版本表
CREATE TABLE character_package_versions (...);

-- 其他表...
```

### V2__add_official_verification.sql

```sql
ALTER TABLE character_packages 
ADD COLUMN is_official BOOLEAN DEFAULT FALSE,
ADD COLUMN verified_at TIMESTAMP NULL,
ADD INDEX idx_official (is_official);
```

---

## 索引策略

### 高频查询字段
- `character_packages.name` (唯一索引)
- `character_packages.status`
- `character_packages.character_type`
- `character_package_versions.status`
- `character_package_versions.sha256` (唯一索引)

### 排序字段
- `character_packages.total_downloads DESC`
- `character_package_versions.published_at DESC`
- `audit_logs.created_at DESC`

### 复合索引
```sql
-- 搜索场景
CREATE INDEX idx_search ON character_packages (status, character_type, total_downloads DESC);

-- 用户包列表
CREATE INDEX idx_user_packages ON character_packages (owner_id, status, created_at DESC);
```

---

## JSON 字段查询示例

### 查询包含特定 keyword 的包

```sql
SELECT * FROM character_packages
WHERE JSON_CONTAINS(keywords_json, '"anime"', '$');
```

### 查询包含特定安全徽章的版本

```sql
SELECT v.* FROM character_package_versions v
JOIN security_scan_reports s ON v.id = s.version_id
WHERE JSON_CONTAINS(s.badges_json, '"PURE_CHARACTER"', '$');
```

---

## 数据归档策略

- `audit_logs`: 保留 6 个月，之后归档到冷存储
- `user_behavior_events`: 保留 3 个月，之后归档
- `character_package_versions` (状态=DELETED): 软删除保留 30 天
- `comments` (状态=DELETED): 软删除保留 7 天

---

## 与 RoxyCode 的字段映射

| RoxyStore 字段 | 来源 | 说明 |
|---|---|---|
| `character_packages.name` | `manifest.name` | 全局唯一包名 |
| `character_packages.display_name` | `manifest.displayName` | 展示名称 |
| `character_packages.description` | `manifest.description` | 包描述 |
| `character_packages.author_name` | `manifest.author.name` | 作者名 |
| `character_packages.author_email` | `manifest.author.email` | 作者邮箱 |
| `character_packages.author_url` | `manifest.author.url` | 作者主页 |
| `character_packages.repository_type` | `manifest.repository.type` | 仓库类型 |
| `character_packages.repository_url` | `manifest.repository.url` | 仓库地址 |
| `character_packages.license` | `manifest.license` | 许可证 |
| `character_packages.keywords_json` | `manifest.keywords` | 关键词 |
| `character_packages.categories_json` | `manifest.categories` | 分类 |
| `character_packages.character_type` | `manifest.metadata.characterType` | 角色类型 |
| `character_packages.age_rating` | `manifest.metadata.ageRating` | 年龄分级 |
| `character_packages.tags_json` | `manifest.metadata.tags` | 标签 |
| `character_package_versions.version` | `manifest.version` | SemVer 版本号 |
| `character_package_versions.manifest_json` | 完整 `manifest.json` | 完整快照 |
| `character_package_versions.character_json` | 完整 `character.json` | 完整快照 |

---

## 设计优势

### 1. 包与版本分离
- 收藏、评论、评分挂在包上，避免版本变化导致引用失效
- 版本相关的审核、扫描、文件清单独立管理
- 支持同一包的多个版本并存

### 2. 契约对齐
- 字段名直接对应 RoxyCode manifest 规范
- 避免商城与 CLI 之间的命名漂移
- JSON 列存储完整快照，保留所有原始信息

### 3. 统一命名
- `character_package` vs `role_package`
- 与 RoxyCode 代码库一致
- 避免与 RBAC 的 role 概念混淆

### 4. 扩展性
- JSON 列支持灵活字段扩展
- 状态机设计支持未来流程优化
- 审计日志记录完整操作历史

---

## 下一步

1. 编写 Flyway 迁移脚本
2. 创建 JPA Entity 类
3. 实现 Repository 层
4. 编写数据库集成测试
