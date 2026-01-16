-- 测试活跃度更新脚本
-- 设置不同活跃度来测试成员小球大小变化

-- 查看当前活跃度分布
SELECT
    up.user_id,
    u.username,
    up.activity_score,
    CASE
        WHEN up.activity_score < 20 THEN '小'
        WHEN up.activity_score < 50 THEN '中'
        WHEN up.activity_score < 100 THEN '大'
        ELSE '超大'
    END as size_level
FROM user_profile up
LEFT JOIN user u ON up.user_id = u.id
WHERE up.group_id IS NOT NULL
ORDER BY up.activity_score DESC
LIMIT 10;

-- 为测试用户设置不同的活跃度值
-- 用户1: 活跃度200 (超大球)
UPDATE user_profile SET activity_score = 200 WHERE user_id = 1;

-- 用户2: 活跃度100 (大球)
UPDATE user_profile SET activity_score = 100 WHERE user_id = 2;

-- 用户3: 活跃度50 (中球)
UPDATE user_profile SET activity_score = 50 WHERE user_id = 3;

-- 用户4: 活跃度20 (小球)
UPDATE user_profile SET activity_score = 20 WHERE user_id = 4;

-- 其他用户: 活跃度5 (最小球)
UPDATE user_profile SET activity_score = 5 WHERE user_id > 4 AND group_id IS NOT NULL;

-- 验证更新结果
SELECT
    up.user_id,
    u.username,
    up.activity_score,
    CONCAT(30 + FLOOR(up.activity_score / 5), 'px') as display_size
FROM user_profile up
LEFT JOIN user u ON up.user_id = u.id
WHERE up.group_id IS NOT NULL
ORDER BY up.activity_score DESC;
