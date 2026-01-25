-- 为document表添加summary字段（AI生成的摘要）
ALTER TABLE document ADD COLUMN summary TEXT COMMENT 'AI生成的文章摘要' AFTER comment_count;
