-- 初始化测试用户数据
-- 密码都是 123456 (BCrypt加密)

INSERT INTO users (username, password, nickname, role, enabled, created_at) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '管理员', 'ADMIN', true, NOW()),
('editor', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '编辑员', 'EDITOR', true, NOW()),
('viewer', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '访客', 'VIEWER', true, NOW())
ON DUPLICATE KEY UPDATE username = username;

-- 初始化存储配额
INSERT INTO storage_quota (user_id, total_quota, used_space, created_at) VALUES
(1, 10737418240, 0, NOW()),
(2, 5368709120, 0, NOW()),
(3, 1073741824, 0, NOW())
ON DUPLICATE KEY UPDATE user_id = user_id;

-- 初始化示例电影内容
INSERT INTO movie_content (movie_id, title, content, content_type, status, version, created_by, created_at, updated_at) VALUES
(1, '示例电影', '# 示例电影介绍\n\n这是一部示例电影的详细介绍。\n\n## 剧情简介\n\n精彩的故事情节...\n\n## 幕后故事\n\n拍摄花絮...', 'MARKDOWN', 'PUBLISHED', 1, 1, NOW(), NOW())
ON DUPLICATE KEY UPDATE movie_id = movie_id;
