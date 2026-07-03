# 数据库设计文档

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
    status ENUM('ACTIVE', 'SUSPENDED', 'DELETED') DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 2. 角色包版本表 (role_package_versions)

```sql
CREATE TABLE role_package_versions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    slug VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    version VARCHAR(50) NOT NULL,
    summary VARCHAR(500),
    description TEXT,
    manifest_json JSON NOT NULL,
    schema_version VARCHAR(20),
    object_key VARCHAR(500) NOT NULL,
    file_sha256 CHAR(64) NOT NULL UNIQUE,
    file_size BIGINT NOT NULL,
    status ENUM('UPLOADED', 'PARSING', 'PARSE_FAILED', 'SCANNING', 
                'SCAN_FAILED', 'PENDING_REVIEW', 'REVIEW_REJECTED', 
                'APPROVED', 'PUBLISHED', 'OFFLINE') DEFAULT 'UPLOADED',
    error_message TEXT,
    owner_id BIGINT NOT NULL,
    download_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    published_at TIMESTAMP NULL,
    
    UNIQUE KEY uk_slug_version (slug, version),
    INDEX idx_slug (slug),
    INDEX idx_status (status),
    INDEX idx_owner (owner_id),
    INDEX idx_sha256 (file_sha256),
    INDEX idx_published (published_at),
    
    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 3. 角色包文件表 (role_package_files)

```sql
CREATE TABLE role_package_files (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL,
    path VARCHAR(500) NOT NULL,
    file_type VARCHAR(50),
    size BIGINT NOT NULL,
    sha256 CHAR(64) NOT NULL,
    is_executable BOOLEAN DEFAULT FALSE,
    risk_level ENUM('SAFE', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL') DEFAULT 'SAFE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_version (version_id),
    INDEX idx_risk (risk_level),
    
    FOREIGN KEY (version_id) REFERENCES role_package_versions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 4. 安全扫描报告表 (security_scan_reports)

```sql
CREATE TABLE security_scan_reports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL UNIQUE,
    status ENUM('PENDING', 'SCANNING', 'COMPLETED', 'FAILED') DEFAULT 'PENDING',
    risk_level ENUM('SAFE', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL') DEFAULT 'SAFE',
    score INT DEFAULT 100,
    badges_json JSON,
    findings_json JSON,
    started_at TIMESTAMP NULL,
    finished_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_version (version_id),
    INDEX idx_status (status),
    INDEX idx_risk (risk_level),
    
    FOREIGN KEY (version_id) REFERENCES role_package_versions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 5. 审核任务表 (review_tasks)

```sql
CREATE TABLE review_tasks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL,
    assignee_id BIGINT NULL,
    status ENUM('PENDING', 'IN_PROGRESS', 'APPROVED', 'REJECTED') DEFAULT 'PENDING',
    decision ENUM('APPROVE', 'REJECT') NULL,
    reject_reason VARCHAR(50),
    reject_message TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_version (version_id),
    INDEX idx_assignee (assignee_id),
    INDEX idx_status (status),
    
    FOREIGN KEY (version_id) REFERENCES role_package_versions(id) ON DELETE CASCADE,
    FOREIGN KEY (assignee_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 6. 审计日志表 (audit_logs)

```sql
CREATE TABLE audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    actor_user_id BIGINT,
    action VARCHAR(100) NOT NULL,
    target_type VARCHAR(50),
    target_id BIGINT,
    before_json JSON,
    after_json JSON,
    ip_address VARCHAR(45),
    user_agent VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_actor (actor_user_id),
    INDEX idx_action (action),
    INDEX idx_target (target_type, target_id),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 7. 用户行为事件表 (user_behavior_events)

```sql
CREATE TABLE user_behavior_events (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    event_type VARCHAR(50) NOT NULL,
    package_id BIGINT,
    version_id BIGINT,
    metadata_json JSON,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_user (user_id),
    INDEX idx_event (event_type),
    INDEX idx_package (package_id),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 8. 收藏表 (favorites)

```sql
CREATE TABLE favorites (
    user_id BIGINT NOT NULL,
    package_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    PRIMARY KEY (user_id, package_id),
    INDEX idx_user (user_id),
    INDEX idx_package (package_id),
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

## Flyway 迁移示例

```sql
-- V1__init_schema.sql
-- 初始化数据库表结构

CREATE TABLE users (
    -- 见上方定义
);

CREATE TABLE role_package_versions (
    -- 见上方定义
);

-- 其他表...
```

## 索引策略

- 高频查询字段: status, slug, owner_id
- 排序字段: created_at, published_at, download_count
- 唯一约束: username, email, file_sha256, (slug, version)
- 外键索引: 自动为 FK 创建索引

## 数据归档策略

- audit_logs: 保留 6 个月，之后归档到冷存储
- user_behavior_events: 保留 3 个月，之后归档
- 已删除的角色包: 软删除保留 30 天

