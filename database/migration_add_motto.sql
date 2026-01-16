-- 为 user_profile 表添加 motto 字段
-- 执行日期: 2026-01-16

ALTER TABLE `user_profile`
ADD COLUMN `motto` VARCHAR(200) COMMENT '个人语录' AFTER `bio`;
