-- 文档阅读记录表（记录用户已读文档）
-- 执行此 SQL 前请确保已选择正确的数据库

-- 创建文档阅读记录表
DROP TABLE IF EXISTS `document_read`;
CREATE TABLE `document_read` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `document_id` bigint NOT NULL COMMENT '文档ID',
  `read_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次阅读时间',
  `last_read_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最近阅读时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_document` (`user_id`, `document_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_document_id` (`document_id`),
  CONSTRAINT `fk_doc_read_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_doc_read_document` FOREIGN KEY (`document_id`) REFERENCES `document` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文档阅读记录表';

-- 给 document 表添加分类内排序字段
ALTER TABLE `document` ADD COLUMN `sort_order` int DEFAULT 0 COMMENT '分类内排序（越大越靠前）' AFTER `is_top`;

-- 添加索引优化查询
ALTER TABLE `document` ADD INDEX `idx_category_sort` (`category_id`, `sort_order` DESC, `created_at` DESC);
