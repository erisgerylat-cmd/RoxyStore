-- V3__fix_seed_passwords.sql
-- 修复 V2 测试账号密码哈希，使文档中的 password123 可以正常登录。

UPDATE users
SET password_hash = '$2a$10$emp4oCCGoIk3GwFQlFheYOntKSuXLEiYHEfPmeUPR.oI8mhZP7Ltu'
WHERE username IN ('admin', 'testuser');
