-- 活跃度验证脚本
-- 用于验证活跃度计算的各个组成部分

-- 查看用户4的详细活跃度数据
SELECT '========================================' AS '';
SELECT '用户4的活跃度详情' AS '';
SELECT '========================================' AS '';

SELECT
    u.id,
    u.username,
    up.activity_score AS 当前活跃度
FROM user u
LEFT JOIN user_profile up ON up.user_id = u.id
WHERE u.id = 4;

SELECT '' AS '';
SELECT '各内容统计' AS '';
SELECT '========================================' AS '';

-- 1. 发表的动态
SELECT
    '发表动态' AS 类型,
    COUNT(*) AS 数量,
    CONCAT(COUNT(*) * 10, ' 分') AS 得分
FROM moment
WHERE user_id = 4 AND is_anonymous = 0
UNION ALL
-- 2. 发表的文档
SELECT
    '发表文档' AS 类型,
    COUNT(*) AS 数量,
    CONCAT(COUNT(*) * 15, ' 分') AS 得分
FROM document
WHERE author_id = 4
UNION ALL
-- 3. 发表的论文
SELECT
    '发表论文' AS 类型,
    COUNT(*) AS 数量,
    CONCAT(COUNT(*) * 20, ' 分') AS 得分
FROM user_publication
WHERE user_id = 4
UNION ALL
-- 4. 发表的语录
SELECT
    '发表语录' AS 类型,
    COUNT(*) AS 数量,
    CONCAT(COUNT(*) * 5, ' 分') AS 得分
FROM user_quote
WHERE user_id = 4 AND is_anonymous = 0
UNION ALL
-- 5. 收到的评论
SELECT
    '收到评论' AS 类型,
    COUNT(*) AS 数量,
    CONCAT(COUNT(*) * 5, ' 分') AS 得分
FROM (
    SELECT mc.id FROM moment_comment mc
    INNER JOIN moment m ON mc.moment_id = m.id
    WHERE m.user_id = 4 AND mc.user_id != 4 AND mc.is_anonymous = 0

    UNION ALL

    SELECT dc.id FROM doc_comment dc
    INNER JOIN document d ON dc.document_id = d.id
    WHERE d.author_id = 4 AND dc.user_id != 4

    UNION ALL

    SELECT qc.id FROM quote_comment qc
    INNER JOIN user_quote uq ON qc.quote_id = uq.id
    WHERE uq.user_id = 4 AND qc.user_id != 4 AND qc.is_anonymous = 0
) AS comments
UNION ALL
-- 6. 发表的评论
SELECT
    '发表评论' AS 类型,
    COUNT(*) AS 数量,
    CONCAT(COUNT(*) * 3, ' 分') AS 得分
FROM (
    SELECT id FROM moment_comment WHERE user_id = 4 AND is_anonymous = 0
    UNION ALL
    SELECT id FROM doc_comment WHERE user_id = 4
    UNION ALL
    SELECT id FROM quote_comment WHERE user_id = 4 AND is_anonymous = 0
) AS given_comments
UNION ALL
-- 7. 收到的点赞
SELECT
    '收到点赞' AS 类型,
    COUNT(*) AS 数量,
    CONCAT(COUNT(*) * 2, ' 分') AS 得分
FROM (
    SELECT mr.id FROM moment_reaction mr
    INNER JOIN moment m ON mr.moment_id = m.id
    WHERE m.user_id = 4 AND mr.user_id != 4

    UNION ALL

    SELECT dv.id FROM document_vote dv
    INNER JOIN document d ON dv.document_id = d.id
    WHERE d.author_id = 4 AND dv.user_id != 4 AND dv.vote_type = 'up'
) AS received_likes
UNION ALL
-- 8. 发出的点赞
SELECT
    '发出点赞' AS 类型,
    COUNT(*) AS 数量,
    CONCAT(COUNT(*) * 1, ' 分') AS 得分
FROM (
    SELECT id FROM moment_reaction WHERE user_id = 4
    UNION ALL
    SELECT id FROM document_vote WHERE user_id = 4 AND vote_type = 'up'
) AS given_likes;

SELECT '' AS '';
SELECT '========================================' AS '';
SELECT '各类型原始数据' AS '';
SELECT '========================================' AS '';

-- 查看各表的原始数据
SELECT '动态列表:' AS 类型, id, user_id, is_anonymous FROM moment WHERE user_id = 4 LIMIT 5;
SELECT '文档列表:' AS 类型, id, author_id FROM document WHERE author_id = 4 LIMIT 5;
SELECT '论文列表:' AS 类型, id, user_id FROM user_publication WHERE user_id = 4 LIMIT 5;
SELECT '语录列表:' AS 类型, id, user_id, is_anonymous FROM user_quote WHERE user_id = 4 LIMIT 5;

-- 计算理论总分
SELECT '' AS '';
SELECT '========================================' AS '';
SELECT '理论总分计算' AS '';
SELECT '========================================' AS '';

SELECT
    (
        (SELECT COUNT(*) FROM moment WHERE user_id = 4 AND is_anonymous = 0) * 10 +
        (SELECT COUNT(*) FROM document WHERE author_id = 4) * 15 +
        (SELECT COUNT(*) FROM user_publication WHERE user_id = 4) * 20 +
        (SELECT COUNT(*) FROM user_quote WHERE user_id = 4 AND is_anonymous = 0) * 5 +
        (
            (SELECT COUNT(*) FROM moment_comment mc INNER JOIN moment m ON mc.moment_id = m.id WHERE m.user_id = 4 AND mc.user_id != 4 AND mc.is_anonymous = 0) +
            (SELECT COUNT(*) FROM doc_comment dc INNER JOIN document d ON dc.document_id = d.id WHERE d.author_id = 4 AND dc.user_id != 4) +
            (SELECT COUNT(*) FROM quote_comment qc INNER JOIN user_quote uq ON qc.quote_id = uq.id WHERE uq.user_id = 4 AND qc.user_id != 4 AND qc.is_anonymous = 0)
        ) * 5 +
        (
            (SELECT COUNT(*) FROM moment_comment WHERE user_id = 4 AND is_anonymous = 0) +
            (SELECT COUNT(*) FROM doc_comment WHERE user_id = 4) +
            (SELECT COUNT(*) FROM quote_comment WHERE user_id = 4 AND is_anonymous = 0)
        ) * 3 +
        (
            (SELECT COUNT(*) FROM moment_reaction mr INNER JOIN moment m ON mr.moment_id = m.id WHERE m.user_id = 4 AND mr.user_id != 4) +
            (SELECT COUNT(*) FROM document_vote dv INNER JOIN document d ON dv.document_id = d.id WHERE d.author_id = 4 AND dv.user_id != 4 AND dv.vote_type = 'up')
        ) * 2 +
        (
            (SELECT COUNT(*) FROM moment_reaction WHERE user_id = 4) +
            (SELECT COUNT(*) FROM document_vote WHERE user_id = 4 AND vote_type = 'up')
        ) * 1
    ) AS 理论总分;

-- 对比实际存储的活跃度
SELECT '' AS '';
SELECT '========================================' AS '';
SELECT '实际vs理论对比' AS '';
SELECT '========================================' AS '';

SELECT
    up.activity_score AS 实际活跃度,
    (
        (SELECT COUNT(*) FROM moment WHERE user_id = 4 AND is_anonymous = 0) * 10 +
        (SELECT COUNT(*) FROM document WHERE author_id = 4) * 15 +
        (SELECT COUNT(*) FROM user_publication WHERE user_id = 4) * 20 +
        (SELECT COUNT(*) FROM user_quote WHERE user_id = 4 AND is_anonymous = 0) * 5 +
        (
            (SELECT COUNT(*) FROM moment_comment mc INNER JOIN moment m ON mc.moment_id = m.id WHERE m.user_id = 4 AND mc.user_id != 4 AND mc.is_anonymous = 0) +
            (SELECT COUNT(*) FROM doc_comment dc INNER JOIN document d ON dc.document_id = d.id WHERE d.author_id = 4 AND dc.user_id != 4) +
            (SELECT COUNT(*) FROM quote_comment qc INNER JOIN user_quote uq ON qc.quote_id = uq.id WHERE uq.user_id = 4 AND qc.user_id != 4 AND qc.is_anonymous = 0)
        ) * 5 +
        (
            (SELECT COUNT(*) FROM moment_comment WHERE user_id = 4 AND is_anonymous = 0) +
            (SELECT COUNT(*) FROM doc_comment WHERE user_id = 4) +
            (SELECT COUNT(*) FROM quote_comment WHERE user_id = 4 AND is_anonymous = 0)
        ) * 3 +
        (
            (SELECT COUNT(*) FROM moment_reaction mr INNER JOIN moment m ON mr.moment_id = m.id WHERE m.user_id = 4 AND mr.user_id != 4) +
            (SELECT COUNT(*) FROM document_vote dv INNER JOIN document d ON dv.document_id = d.id WHERE d.author_id = 4 AND dv.user_id != 4 AND dv.vote_type = 'up')
        ) * 2 +
        (
            (SELECT COUNT(*) FROM moment_reaction WHERE user_id = 4) +
            (SELECT COUNT(*) FROM document_vote WHERE user_id = 4 AND vote_type = 'up')
        ) * 1
    ) AS 理论活跃度,
    CASE
        WHEN up.activity_score = (
            (SELECT COUNT(*) FROM moment WHERE user_id = 4 AND is_anonymous = 0) * 10 +
            (SELECT COUNT(*) FROM document WHERE author_id = 4) * 15 +
            (SELECT COUNT(*) FROM user_publication WHERE user_id = 4) * 20 +
            (SELECT COUNT(*) FROM user_quote WHERE user_id = 4 AND is_anonymous = 0) * 5 +
            (
                (SELECT COUNT(*) FROM moment_comment mc INNER JOIN moment m ON mc.moment_id = m.id WHERE m.user_id = 4 AND mc.user_id != 4 AND mc.is_anonymous = 0) +
                (SELECT COUNT(*) FROM doc_comment dc INNER JOIN document d ON dc.document_id = d.id WHERE d.author_id = 4 AND dc.user_id != 4) +
                (SELECT COUNT(*) FROM quote_comment qc INNER JOIN user_quote uq ON qc.quote_id = uq.id WHERE uq.user_id = 4 AND qc.user_id != 4 AND qc.is_anonymous = 0)
            ) * 5 +
            (
                (SELECT COUNT(*) FROM moment_comment WHERE user_id = 4 AND is_anonymous = 0) +
                (SELECT COUNT(*) FROM doc_comment WHERE user_id = 4) +
                (SELECT COUNT(*) FROM quote_comment WHERE user_id = 4 AND is_anonymous = 0)
            ) * 3 +
            (
                (SELECT COUNT(*) FROM moment_reaction mr INNER JOIN moment m ON mr.moment_id = m.id WHERE m.user_id = 4 AND mr.user_id != 4) +
                (SELECT COUNT(*) FROM document_vote dv INNER JOIN document d ON dv.document_id = d.id WHERE d.author_id = 4 AND dv.user_id != 4 AND dv.vote_type = 'up')
            ) * 2 +
            (
                (SELECT COUNT(*) FROM moment_reaction WHERE user_id = 4) +
                (SELECT COUNT(*) FROM document_vote WHERE user_id = 4 AND vote_type = 'up')
            ) * 1
        )
        THEN '✅ 一致'
        ELSE '❌ 不一致，需要重新计算'
    END AS 状态
FROM user u
LEFT JOIN user_profile up ON up.user_id = u.id
WHERE u.id = 4;
