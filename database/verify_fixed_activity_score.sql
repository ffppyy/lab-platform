-- 活跃度验证脚本（修复后）
-- 用于验证活跃度计算的各个组成部分

-- 查看用户4的详细活跃度数据
SELECT '========================================' AS '';
SELECT '用户4的活跃度详情（修复后）' AS '';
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
-- 3. 认领的论文（使用正确的计算公式）
SELECT
    '认领论文' AS 类型,
    COUNT(*) AS 数量,
    CONCAT('详见下方计算') AS 得分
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
SELECT '论文认领详情（使用新的计算公式）' AS '';
SELECT '========================================' AS '';

-- 查看用户4认领的每篇论文的详细信息
SELECT
    p.id AS 论文ID,
    p.title AS 论文标题,
    p.venue AS 发表期刊,
    up.author_order AS 作者顺序,
    up.is_first_author AS 是否第一作者,
    up.is_corresponding_author AS 是否通讯作者,
    up.contribution_type AS 贡献类型,
    CASE
        WHEN p.venue LIKE '%Nature%' OR p.venue LIKE '%Science%' OR p.venue LIKE '%Cell%'
            THEN '顶刊 (基础100分)'
        ELSE '普通期刊 (基础50分)'
    END AS 期刊级别,
    CASE
        WHEN p.venue LIKE '%Nature%' OR p.venue LIKE '%Science%' OR p.venue LIKE '%Cell%'
        THEN
            CASE up.author_order
                WHEN 1 THEN '系数 5.0 → 500分'
                WHEN 2 THEN '系数 4.0 → 400分'
                ELSE '系数 2.0 → 200分'
            END
        ELSE
            CASE up.author_order
                WHEN 1 THEN '系数 4.0 → 200分'
                WHEN 2 THEN '系数 0.8 → 40分'
                WHEN 3 THEN '系数 0.6 → 30分'
                ELSE '系数 0.4 → 20分'
            END
    END AS 计算公式,
    CASE
        WHEN up.is_corresponding_author = 1 THEN
            CASE
                WHEN p.venue LIKE '%Nature%' OR p.venue LIKE '%Science%' OR p.venue LIKE '%Cell%'
                THEN '+ 通讯作者加分 50'
                ELSE '+ 通讯作者加分 25'
            END
        ELSE '+ 通讯作者加分 0'
    END AS 通讯作者加分
FROM user_publication up
INNER JOIN publication p ON up.publication_id = p.id
WHERE up.user_id = 4;

-- 计算理论总分（不含论文）
SELECT '' AS '';
SELECT '========================================' AS '';
SELECT '理论总分计算（不含论文认领）' AS '';
SELECT '========================================' AS '';

SELECT
    (
        (SELECT COUNT(*) FROM moment WHERE user_id = 4 AND is_anonymous = 0) * 10 +
        (SELECT COUNT(*) FROM document WHERE author_id = 4) * 15 +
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
    ) AS 内容与互动得分;

SELECT '' AS '';
SELECT '========================================' AS '';
SELECT '修复说明' AS '';
SELECT '========================================' AS '';

SELECT '论文认领的活跃度现在使用正确的计算公式：
1. 不再是固定的每篇20分
2. 而是根据期刊级别、作者顺序、通讯作者身份动态计算
3. 顶刊第1作者：500分，第2作者：400分，其他：200分
4. 普通期刊第1作者：200分，第2作者：40分，第3作者：30分，其他：20分
5. 通讯作者额外加分：顶刊+50分，普通+25分
6. 定时任务每天凌晨2点重新计算，确保分数正确' AS 说明;
