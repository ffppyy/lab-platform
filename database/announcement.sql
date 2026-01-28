-- 系统公告表
CREATE TABLE IF NOT EXISTS `announcement` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `title` varchar(200) DEFAULT NULL COMMENT '公告标题',
  `content` text NOT NULL COMMENT '公告内容',
  `type` varchar(20) DEFAULT 'notice' COMMENT '公告类型：notice-通知, activity-活动, update-更新, important-重要',
  `is_top` tinyint(1) DEFAULT 0 COMMENT '是否置顶：0-否，1-是',
  `is_enabled` tinyint(1) DEFAULT 1 COMMENT '是否启用：0-禁用，1-启用',
  `publisher_id` bigint(20) DEFAULT NULL COMMENT '发布者ID',
  `publisher_name` varchar(50) DEFAULT NULL COMMENT '发布者姓名',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_is_enabled` (`is_enabled`),
  KEY `idx_is_top` (`is_top`),
  KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统公告表';

-- 插入初始公告数据
INSERT INTO `announcement` (`title`, `content`, `type`, `is_top`, `is_enabled`, `publisher_name`) VALUES
('欢迎来到实验室协作平台', '欢迎来到实验室协作平台！这里是实验室成员交流学习的家园。', 'notice', 1, 1, '系统'),
('AI助手已上线', '新功能：AI助手已上线，可以帮助解答学术问题，快来体验吧~', 'update', 0, 1, '系统'),
('知识库功能更新', '知识库新增文档分类和阅读统计功能，欢迎大家积极分享学习笔记。', 'update', 0, 1, '系统');
