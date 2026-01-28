-- =============================================
-- 1. 用户表添加角色字段
-- =============================================
-- 先检查字段是否存在，不存在则添加
-- 如果执行报错"Duplicate column name"说明字段已存在，可忽略
ALTER TABLE `user` ADD COLUMN `role` VARCHAR(20) DEFAULT 'user' COMMENT '角色：user-普通用户 admin-管理员';

-- 设置管理员（根据实际情况修改用户ID）
UPDATE `user` SET `role` = 'admin' WHERE `id` = 1;

-- =============================================
-- 2. 系统更新日志表
-- =============================================
-- 用于记录平台每次的版本更新内容

CREATE TABLE IF NOT EXISTS `changelog` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `version` varchar(20) NOT NULL COMMENT '版本号，如 v2.1.0',
  `title` varchar(100) NOT NULL COMMENT '更新标题',
  `content` text COMMENT '更新内容（支持Markdown格式）',
  `type` varchar(20) DEFAULT 'feature' COMMENT '类型：feature-新功能, fix-修复, improve-优化, security-安全',
  `release_date` date NOT NULL COMMENT '发布日期',
  `is_major` tinyint(1) DEFAULT 0 COMMENT '是否重大更新：0-否 1-是',
  `created_by` bigint DEFAULT NULL COMMENT '创建者ID',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_version` (`version`),
  KEY `idx_release_date` (`release_date`),
  KEY `idx_type` (`type`),
  KEY `idx_created_by` (`created_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统更新日志';

-- 插入示例数据
INSERT INTO `changelog` (`version`, `title`, `content`, `type`, `release_date`, `is_major`) VALUES
('v2.0.0', '全新2.0版本发布', '- 全新的UI设计，更加现代化\n- 新增星际空间功能\n- 新增知识库文档系统\n- 新增动态墙社交功能\n- 优化整体性能', 'feature', '2024-01-15', 1),
('v2.1.0', '新增相册与大事记功能', '- 新增实验室相册功能\n- 新增大事记时间轴\n- 支持手机扫码上传图片\n- 优化图片加载性能', 'feature', '2024-01-20', 0),
('v2.1.1', '修复若干问题', '- 修复图片上传偶发失败的问题\n- 修复移动端适配问题\n- 优化页面加载速度', 'fix', '2024-01-22', 0),
('v2.2.0', '新增更新日志功能', '- 新增系统更新日志页面\n- 支持按类型和年份筛选\n- 支持管理员添加更新记录', 'feature', CURDATE(), 0);
