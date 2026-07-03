-- V1__init_character_packages.sql
-- RoxyStore 初始化数据库表结构
-- 基于 database-design-v2.md

-- ============================================
-- 用户表
-- ============================================
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    email VARCHAR(255) NOT NULL UNIQUE COMMENT '邮箱',
    password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
    display_name VARCHAR(100) COMMENT '显示名称',
    avatar_url VARCHAR(500) COMMENT '头像URL',
    bio VARCHAR(500) COMMENT '个人简介',
    status ENUM('ACTIVE', 'SUSPENDED', 'DELETED') DEFAULT 'ACTIVE' COMMENT '状态',
    email_verified BOOLEAN DEFAULT FALSE COMMENT '邮箱是否验证',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ============================================
-- 角色包表 (包级别)
-- ============================================
CREATE TABLE character_packages (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL UNIQUE COMMENT '包名 (manifest.name, 全局唯一)',
    display_name VARCHAR(100) NOT NULL COMMENT '显示名称 (manifest.displayName)',
    description VARCHAR(500) COMMENT '描述',
    author_name VARCHAR(100) NOT NULL COMMENT '作者名称 (manifest.author.name)',
    author_email VARCHAR(255) COMMENT '作者邮箱',
    author_url VARCHAR(500) COMMENT '作者主页',
    owner_id BIGINT NOT NULL COMMENT '所有者用户ID',
    latest_version_id BIGINT COMMENT '最新版本ID',
    total_downloads BIGINT DEFAULT 0 COMMENT '总下载数',
    favorite_count INT DEFAULT 0 COMMENT '收藏数',
    rating_avg DECIMAL(3,2) DEFAULT 0.00 COMMENT '平均评分',
    rating_count INT DEFAULT 0 COMMENT '评分数',
    is_official BOOLEAN DEFAULT FALSE COMMENT '是否官方认证',
    repository_type VARCHAR(20) COMMENT '仓库类型',
    repository_url VARCHAR(500) COMMENT '仓库URL',
    license VARCHAR(50) COMMENT '许可证',
    keywords JSON COMMENT '关键词数组',
    categories JSON COMMENT '分类数组',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_name (name),
    INDEX idx_owner (owner_id),
    INDEX idx_downloads (total_downloads DESC),
    INDEX idx_rating (rating_avg DESC),
    INDEX idx_created (created_at DESC),

    FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色包表';

-- ============================================
-- 角色包版本表 (版本级别)
-- ============================================
CREATE TABLE character_package_versions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    package_id BIGINT NOT NULL COMMENT '包ID',
    version VARCHAR(50) NOT NULL COMMENT '版本号 (manifest.version)',
    manifest_json JSON NOT NULL COMMENT '完整 manifest.json 快照',
    character_json JSON NOT NULL COMMENT '完整 character.json 快照',
    status ENUM(
        'UPLOADED',
        'PARSING',
        'PARSE_FAILED',
        'SCANNING',
        'SCAN_FAILED',
        'PENDING_REVIEW',
        'REVIEW_REJECTED',
        'APPROVED',
        'PUBLISHED',
        'OFFLINE'
    ) DEFAULT 'UPLOADED' COMMENT '状态',
    error_message TEXT COMMENT '错误信息',
    file_sha256 CHAR(64) NOT NULL UNIQUE COMMENT 'SHA-256 哈希',
    file_size BIGINT NOT NULL COMMENT '文件大小 (字节)',
    object_key VARCHAR(500) NOT NULL COMMENT '对象存储Key',
    download_count INT DEFAULT 0 COMMENT '下载数',
    schema_version VARCHAR(20) NOT NULL COMMENT 'Schema 版本',
    engines_roxycode VARCHAR(50) COMMENT 'RoxyCode 版本要求',
    published_at TIMESTAMP NULL COMMENT '发布时间',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE KEY uk_package_version (package_id, version),
    INDEX idx_package (package_id),
    INDEX idx_status (status),
    INDEX idx_sha256 (file_sha256),
    INDEX idx_published (published_at DESC),

    FOREIGN KEY (package_id) REFERENCES character_packages(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色包版本表';

-- ============================================
-- 角色包文件清单表
-- ============================================
CREATE TABLE character_package_files (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL COMMENT '版本ID',
    path VARCHAR(500) NOT NULL COMMENT '文件路径',
    file_type VARCHAR(50) COMMENT '文件类型',
    size BIGINT NOT NULL COMMENT '文件大小',
    sha256 CHAR(64) NOT NULL COMMENT 'SHA-256',
    is_executable BOOLEAN DEFAULT FALSE COMMENT '是否可执行',
    risk_level ENUM('SAFE', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL') DEFAULT 'SAFE' COMMENT '风险级别',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    INDEX idx_version (version_id),
    INDEX idx_risk (risk_level),

    FOREIGN KEY (version_id) REFERENCES character_package_versions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色包文件清单表';

-- ============================================
-- 安全扫描报告表
-- ============================================
CREATE TABLE security_scan_reports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL UNIQUE COMMENT '版本ID',
    status ENUM('PENDING', 'SCANNING', 'COMPLETED', 'FAILED') DEFAULT 'PENDING' COMMENT '扫描状态',
    risk_level ENUM('SAFE', 'LOW', 'MEDIUM', 'HIGH', 'CRITICAL') DEFAULT 'SAFE' COMMENT '风险级别',
    score INT DEFAULT 100 COMMENT '安全分数',
    has_hooks BOOLEAN DEFAULT FALSE COMMENT '是否包含 hooks',
    has_workflows BOOLEAN DEFAULT FALSE COMMENT '是否包含 workflows',
    has_prompts BOOLEAN DEFAULT FALSE COMMENT '是否包含 prompts',
    has_tools BOOLEAN DEFAULT FALSE COMMENT '是否包含 tools',
    badges_json JSON COMMENT '徽章数组',
    findings_json JSON COMMENT '发现问题数组',
    started_at TIMESTAMP NULL COMMENT '开始时间',
    finished_at TIMESTAMP NULL COMMENT '完成时间',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    INDEX idx_version (version_id),
    INDEX idx_status (status),
    INDEX idx_risk (risk_level),

    FOREIGN KEY (version_id) REFERENCES character_package_versions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='安全扫描报告表';

-- ============================================
-- 审核任务表
-- ============================================
CREATE TABLE review_tasks (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    version_id BIGINT NOT NULL COMMENT '版本ID',
    assignee_id BIGINT NULL COMMENT '审核员ID',
    status ENUM('PENDING', 'IN_PROGRESS', 'APPROVED', 'REJECTED') DEFAULT 'PENDING' COMMENT '状态',
    decision ENUM('APPROVE', 'REJECT') NULL COMMENT '决策',
    reject_reason VARCHAR(50) COMMENT '拒绝原因代码',
    reject_message TEXT COMMENT '拒绝原因详细说明',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_version (version_id),
    INDEX idx_assignee (assignee_id),
    INDEX idx_status (status),

    FOREIGN KEY (version_id) REFERENCES character_package_versions(id) ON DELETE CASCADE,
    FOREIGN KEY (assignee_id) REFERENCES users(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审核任务表';

-- ============================================
-- 收藏表
-- ============================================
CREATE TABLE favorites (
    user_id BIGINT NOT NULL COMMENT '用户ID',
    package_id BIGINT NOT NULL COMMENT '包ID',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',

    PRIMARY KEY (user_id, package_id),
    INDEX idx_user (user_id),
    INDEX idx_package (package_id),

    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    FOREIGN KEY (package_id) REFERENCES character_packages(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收藏表';

-- ============================================
-- 评分表
-- ============================================
CREATE TABLE ratings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    package_id BIGINT NOT NULL COMMENT '包ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    rating INT NOT NULL COMMENT '评分 (1-5)',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE KEY uk_package_user (package_id, user_id),
    INDEX idx_package (package_id),
    INDEX idx_user (user_id),

    FOREIGN KEY (package_id) REFERENCES character_packages(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,

    CONSTRAINT chk_rating CHECK (rating >= 1 AND rating <= 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评分表';

-- ============================================
-- 评论表
-- ============================================
CREATE TABLE reviews (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    package_id BIGINT NOT NULL COMMENT '包ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    content TEXT NOT NULL COMMENT '评论内容',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_package (package_id),
    INDEX idx_user (user_id),
    INDEX idx_created (created_at DESC),

    FOREIGN KEY (package_id) REFERENCES character_packages(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='评论表';

-- ============================================
-- 用户行为事件表
-- ============================================
CREATE TABLE user_behavior_events (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT COMMENT '用户ID (可为空，未登录用户)',
    event_type VARCHAR(50) NOT NULL COMMENT '事件类型',
    package_id BIGINT COMMENT '包ID',
    version_id BIGINT COMMENT '版本ID',
    metadata_json JSON COMMENT '元数据',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    INDEX idx_user (user_id),
    INDEX idx_event (event_type),
    INDEX idx_package (package_id),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户行为事件表';

-- ============================================
-- 审计日志表
-- ============================================
CREATE TABLE audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    actor_user_id BIGINT COMMENT '操作者ID',
    action VARCHAR(100) NOT NULL COMMENT '操作',
    target_type VARCHAR(50) COMMENT '目标类型',
    target_id BIGINT COMMENT '目标ID',
    before_json JSON COMMENT '操作前状态',
    after_json JSON COMMENT '操作后状态',
    ip_address VARCHAR(45) COMMENT 'IP地址',
    user_agent VARCHAR(500) COMMENT 'User Agent',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    INDEX idx_actor (actor_user_id),
    INDEX idx_action (action),
    INDEX idx_target (target_type, target_id),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审计日志表';
