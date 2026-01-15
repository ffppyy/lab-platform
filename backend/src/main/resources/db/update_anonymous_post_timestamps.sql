-- 更新匿名帖子表中没有创建时间的记录
-- 为NULL的created_at和updated_at设置默认值
-- 使用ID作为参考，ID越小表示创建越早，设置更早的时间

UPDATE `anonymous_post`
SET
    `created_at` = DATE_SUB(NOW(), INTERVAL (id * 10) MINUTE),
    `updated_at` = DATE_SUB(NOW(), INTERVAL (id * 10) MINUTE)
WHERE
    `created_at` IS NULL OR `updated_at` IS NULL;

-- 为未来的ID预留下空间，确保新创建的帖子时间更晚
