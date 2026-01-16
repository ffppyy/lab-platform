-- 初始化所有用户的活跃度为0
-- 执行日期: 2026-01-16

UPDATE user_profile SET activity_score = 0 WHERE activity_score IS NULL;
UPDATE user_profile SET activity_score = 0;

-- 查看活跃度分布
SELECT
    up.user_id,
    u.username,
    up.activity_score,
    (SELECT COUNT(*) FROM moment WHERE user_id = up.user_id) as moment_count,
    (SELECT COUNT(*) FROM moment_comment WHERE user_id = up.user_id) as comment_count,
    (SELECT COUNT(*) FROM moment_like WHERE user_id = up.user_id) as like_count
FROM user_profile up
LEFT JOIN user u ON up.user_id = u.id
ORDER BY up.activity_score DESC;
