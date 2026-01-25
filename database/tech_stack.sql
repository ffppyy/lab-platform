-- 技术栈表
CREATE TABLE IF NOT EXISTS `tech_stack` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '技术栈ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `name` VARCHAR(100) NOT NULL COMMENT '技术名称',
    `icon` VARCHAR(255) COMMENT '图标名称或URL',
    `background` VARCHAR(50) COMMENT '背景颜色',
    `category` VARCHAR(50) DEFAULT 'frontend' COMMENT '分类：frontend-前端, backend-后端, database-数据库, devops-运维, tool-工具, design-设计',
    `proficiency` INT DEFAULT 50 COMMENT '熟练度(0-100)',
    `sort_order` INT DEFAULT 0 COMMENT '排序权重',
    `is_show` TINYINT DEFAULT 1 COMMENT '是否显示：0-否 1-是',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_category` (`category`),
    KEY `idx_sort_order` (`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='技术栈';

-- 插入示例数据（用户ID=1）
INSERT INTO `tech_stack` (`user_id`, `name`, `icon`, `background`, `category`, `proficiency`, `sort_order`) VALUES
-- 前端技术
(1, 'HTML', 'HTML', '#f74916', 'frontend', 90, 1),
(1, 'CSS', 'CSS', '#3e95f1', 'frontend', 85, 2),
(1, 'JavaScript', 'JavaScript', '#fbcb34', 'frontend', 85, 3),
(1, 'TypeScript', 'TypeScript', '#3178c6', 'frontend', 80, 4),
(1, 'Vue', 'Vue', '#42b883', 'frontend', 90, 5),
(1, 'React', 'React', '#20232a', 'frontend', 70, 6),
(1, 'Vite', 'Vite', '#977bf5', 'frontend', 85, 7),
(1, 'Pinia', 'Pinia', '#ffd859', 'frontend', 80, 8),
(1, 'Webpack', 'Webpack', '#8dd6f9', 'frontend', 65, 9),
-- 后端技术
(1, 'Nodejs', 'Nodejs', '#333333', 'backend', 75, 10),
(1, 'Python', 'Python', '#3776ab', 'backend', 80, 11),
(1, 'Java', 'Java', '#007396', 'backend', 85, 12),
(1, 'Spring', 'Spring', '#6db33f', 'backend', 80, 13),
(1, 'Flask', 'Flask', '#000000', 'backend', 70, 14),
-- 数据库
(1, 'MySQL', 'MySQL', '#4479a1', 'database', 85, 15),
(1, 'Redis', 'Redis', '#dc382d', 'database', 75, 16),
-- 工具
(1, 'Git', 'GitHub', '#181717', 'tool', 85, 17),
(1, 'Docker', 'Docker', '#2496ed', 'tool', 70, 18),
-- 设计
(1, 'PS', 'PS', '#031d26', 'design', 60, 19),
(1, 'Ai', 'Ai', '#251301', 'design', 55, 20);
