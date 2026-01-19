-- 为 post_vote_record 表添加 updated_at 字段
ALTER TABLE `post_vote_record`
ADD COLUMN `updated_at` datetime NULL DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间' AFTER `created_at`;
