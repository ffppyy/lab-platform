-- 为user_profile表添加birthday字段（生日）
ALTER TABLE user_profile ADD COLUMN birthday DATE COMMENT '生日' AFTER graduation_date;
