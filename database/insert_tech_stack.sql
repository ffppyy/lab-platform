-- 技术栈数据初始化
-- 图标使用内联SVG方式在前端渲染，不依赖外部CDN
-- icon字段可留空，前端会根据name匹配内置的SVG图标

-- 清空现有数据（可选，谨慎使用）
-- TRUNCATE TABLE tech_stack;

-- 插入技术栈数据
INSERT INTO tech_stack (user_id, name, icon, background, category, proficiency, sort_order, is_show) VALUES
-- 前端技术
(NULL, 'Vue 3', NULL, '#42b883', 'frontend', 90, 1, 1),
(NULL, 'TypeScript', NULL, '#3178c6', 'frontend', 85, 2, 1),
(NULL, 'JavaScript', NULL, '#f7df1e', 'frontend', 90, 3, 1),
(NULL, 'HTML5', NULL, '#e34f26', 'frontend', 95, 4, 1),
(NULL, 'CSS3', NULL, '#1572b6', 'frontend', 90, 5, 1),
(NULL, 'Sass', NULL, '#cf649a', 'frontend', 80, 6, 1),
(NULL, 'Element Plus', NULL, '#409eff', 'frontend', 85, 7, 1),
(NULL, 'Vite', NULL, '#646cff', 'frontend', 80, 8, 1),

-- 后端技术
(NULL, 'Spring Boot', NULL, '#6db33f', 'backend', 85, 10, 1),
(NULL, 'Java', NULL, '#007396', 'backend', 85, 11, 1),
(NULL, 'MyBatis', NULL, '#000000', 'backend', 80, 12, 1),

-- 数据库
(NULL, 'MySQL', NULL, '#4479a1', 'database', 85, 20, 1),
(NULL, 'Redis', NULL, '#dc382d', 'database', 75, 21, 1),

-- 运维部署
(NULL, 'Docker', NULL, '#2496ed', 'devops', 70, 30, 1),
(NULL, 'Nginx', NULL, '#009639', 'devops', 75, 31, 1),
(NULL, 'Linux', NULL, '#fcc624', 'devops', 70, 32, 1),

-- 工具
(NULL, 'Git', NULL, '#f05032', 'tool', 85, 40, 1),
(NULL, 'GitHub', NULL, '#181717', 'tool', 80, 41, 1),
(NULL, 'VS Code', NULL, '#007acc', 'tool', 90, 42, 1),
(NULL, 'IntelliJ IDEA', NULL, '#000000', 'tool', 85, 43, 1);

-- 查看插入结果
-- SELECT * FROM tech_stack ORDER BY sort_order;
