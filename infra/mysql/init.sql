-- RoxyStore 数据库初始化脚本

CREATE DATABASE IF NOT EXISTS roxystore CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE roxystore;

-- 基础健康检查表
CREATE TABLE IF NOT EXISTS health_check (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    checked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    status VARCHAR(20) DEFAULT 'UP'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 插入初始数据
INSERT INTO health_check (status) VALUES ('UP');
