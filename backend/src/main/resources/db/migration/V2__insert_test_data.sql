-- V2__insert_test_data.sql
-- 插入测试数据

-- 插入测试用户
INSERT INTO users (username, email, password_hash, display_name, status, email_verified) VALUES
('admin', 'admin@roxycode.dev', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Admin User', 'ACTIVE', TRUE),
('testuser', 'test@roxycode.dev', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'Test User', 'ACTIVE', TRUE);

-- 注：密码哈希对应的明文密码为 'password123'
