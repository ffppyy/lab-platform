-- 为 anonymous_comment 表添加多级评论支持
ALTER TABLE `anonymous_comment`
ADD COLUMN `parent_id` BIGINT DEFAULT NULL COMMENT '父评论ID（NULL表示顶级评论）' AFTER `post_id`,
ADD COLUMN `reply_to_nickname` VARCHAR(50) DEFAULT NULL COMMENT '被回复者的昵称' AFTER `parent_id`,
ADD INDEX `idx_parent_id` (`parent_id`);
