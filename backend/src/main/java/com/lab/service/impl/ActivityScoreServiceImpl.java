package com.lab.service.impl;

import com.lab.entity.Publication;
import com.lab.service.ActivityScoreService;
import com.lab.service.PublicationService;
import com.lab.service.TopVenueService;
import com.lab.service.UserProfileService;
import com.lab.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 活跃度服务实现
 *
 * @author lab
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityScoreServiceImpl implements ActivityScoreService {

    private final JdbcTemplate jdbcTemplate;
    private final UserProfileService userProfileService;
    private final UserService userService;
    private final PublicationService publicationService;
    private final TopVenueService topVenueService;

    @Override
    public void calculateAndUpdateActivityScore(Long userId) {
        try {
            int totalScore = 0;

            // 1. 发表的动态数量：+10分/篇
            Integer momentCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment WHERE user_id = ? AND is_anonymous = 0",
                    Integer.class,
                    userId
            );
            int momentScore = (momentCount != null ? momentCount : 0) * 10;
            totalScore += momentScore;

            // 2. 发表的文档数量：+15分/篇
            Integer documentCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM document WHERE author_id = ?",
                    Integer.class,
                    userId
            );
            int documentScore = (documentCount != null ? documentCount : 0) * 15;
            totalScore += documentScore;

            // 3. 认领论文的活跃度：根据期刊级别、作者顺序、通讯作者身份计算
            // 需要重新计算，因为定时任务会重置活跃度分数
            List<Long> publicationIds = jdbcTemplate.queryForList(
                    "SELECT publication_id FROM user_publication WHERE user_id = ?",
                    Long.class,
                    userId
            );

            int publicationClaimScore = 0;
            for (Long publicationId : publicationIds) {
                Publication publication = publicationService.getById(publicationId);
                if (publication != null) {
                    // 获取该用户对此论文的认领信息
                    Integer authorOrder = jdbcTemplate.queryForObject(
                            "SELECT author_order FROM user_publication WHERE user_id = ? AND publication_id = ?",
                            Integer.class,
                            userId, publicationId
                    );
                    Boolean isCorrespondingAuthor = jdbcTemplate.queryForObject(
                            "SELECT is_corresponding_author FROM user_publication WHERE user_id = ? AND publication_id = ?",
                            Boolean.class,
                            userId, publicationId
                    );

                    int points = calculatePublicationPoints(publication, authorOrder, isCorrespondingAuthor);
                    publicationClaimScore += points;
                }
            }
            totalScore += publicationClaimScore;

            // 4. 发表的语录数量：+5分/条
            Integer quoteCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM user_quote WHERE user_id = ? AND is_anonymous = 0",
                    Integer.class,
                    userId
            );
            int quoteScore = (quoteCount != null ? quoteCount : 0) * 5;
            totalScore += quoteScore;

            // 5. 收到的评论数量（动态+文档）：+5分/条
            // 动态收到的评论
            Integer receivedMomentCommentsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment_comment mc " +
                            "INNER JOIN moment m ON mc.moment_id = m.id " +
                            "WHERE m.user_id = ? AND mc.user_id != ? AND mc.is_anonymous = 0",
                    Integer.class,
                    userId, userId
            );

            // 文档收到的评论
            Integer receivedDocCommentsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM doc_comment dc " +
                            "INNER JOIN document d ON dc.document_id = d.id " +
                            "WHERE d.author_id = ? AND dc.user_id != ?",
                    Integer.class,
                    userId, userId
            );

            // 语录收到的评论
            Integer receivedQuoteCommentsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM quote_comment qc " +
                            "INNER JOIN user_quote uq ON qc.quote_id = uq.id " +
                            "WHERE uq.user_id = ? AND qc.user_id != ? AND qc.is_anonymous = 0",
                    Integer.class,
                    userId, userId
            );

            int totalReceivedComments = (receivedMomentCommentsCount != null ? receivedMomentCommentsCount : 0) +
                    (receivedDocCommentsCount != null ? receivedDocCommentsCount : 0) +
                    (receivedQuoteCommentsCount != null ? receivedQuoteCommentsCount : 0);
            int receivedCommentsScore = totalReceivedComments * 5;
            totalScore += receivedCommentsScore;

            // 6. 发表的评论数量：+3分/条
            // 发表的动态评论
            Integer givenMomentCommentsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment_comment WHERE user_id = ? AND is_anonymous = 0",
                    Integer.class,
                    userId
            );

            // 发表的文档评论
            Integer givenDocCommentsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM doc_comment WHERE user_id = ?",
                    Integer.class,
                    userId
            );

            // 发表的语录评论
            Integer givenQuoteCommentsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM quote_comment WHERE user_id = ? AND is_anonymous = 0",
                    Integer.class,
                    userId
            );

            int totalGivenComments = (givenMomentCommentsCount != null ? givenMomentCommentsCount : 0) +
                    (givenDocCommentsCount != null ? givenDocCommentsCount : 0) +
                    (givenQuoteCommentsCount != null ? givenQuoteCommentsCount : 0);
            int givenCommentsScore = totalGivenComments * 3;
            totalScore += givenCommentsScore;

            // 7. 收到的点赞数量：+2分/个
            // 动态收到的点赞
            Integer receivedMomentLikesCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment_reaction mr " +
                            "INNER JOIN moment m ON mr.moment_id = m.id " +
                            "WHERE m.user_id = ? AND mr.user_id != ?",
                    Integer.class,
                    userId, userId
            );

            // 文档收到的点赞
            Integer receivedDocLikesCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM document_vote dv " +
                            "INNER JOIN document d ON dv.document_id = d.id " +
                            "WHERE d.author_id = ? AND dv.user_id != ? AND dv.vote_type = 'up'",
                    Integer.class,
                    userId, userId
            );

            int totalReceivedLikes = (receivedMomentLikesCount != null ? receivedMomentLikesCount : 0) +
                    (receivedDocLikesCount != null ? receivedDocLikesCount : 0);
            int receivedLikesScore = totalReceivedLikes * 2;
            totalScore += receivedLikesScore;

            // 8. 发出的点赞数量：+1分/个
            // 发出的动态点赞
            Integer givenMomentLikesCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment_reaction WHERE user_id = ?",
                    Integer.class,
                    userId
            );

            // 发出的文档点赞
            Integer givenDocLikesCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM document_vote WHERE user_id = ? AND vote_type = 'up'",
                    Integer.class,
                    userId
            );

            int totalGivenLikes = (givenMomentLikesCount != null ? givenMomentLikesCount : 0) +
                    (givenDocLikesCount != null ? givenDocLikesCount : 0);
            int givenLikesScore = totalGivenLikes * 1;
            totalScore += givenLikesScore;

            // 更新到数据库
            jdbcTemplate.update(
                    "UPDATE user_profile SET activity_score = ? WHERE user_id = ?",
                    totalScore,
                    userId
            );

            log.info("用户 {} 活跃度已更新: {} 分\n" +
                    "  - 发表动态:{}篇 (+{}分)\n" +
                    "  - 发表文档:{}篇 (+{}分)\n" +
                    "  - 认领论文:{}篇 (+{}分)\n" +
                    "  - 发表语录:{}条 (+{}分)\n" +
                    "  - 收到评论:{}条 (+{}分)\n" +
                    "  - 发表评论:{}条 (+{}分)\n" +
                    "  - 收到点赞:{}个 (+{}分)\n" +
                    "  - 发出点赞:{}个 (+{}分)",
                    userId, totalScore,
                    momentCount, momentScore,
                    documentCount, documentScore,
                    publicationIds.size(), publicationClaimScore,
                    quoteCount, quoteScore,
                    totalReceivedComments, receivedCommentsScore,
                    totalGivenComments, givenCommentsScore,
                    totalReceivedLikes, receivedLikesScore,
                    totalGivenLikes, givenLikesScore);

        } catch (Exception e) {
            log.error("计算用户 {} 活跃度失败: {}", userId, e.getMessage(), e);
        }
    }

    @Override
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行一次
    public void calculateAllUsersActivityScore() {
        log.info("开始计算所有用户的活跃度...");

        try {
            // 获取所有用户ID（避免直接SQL查询user表，兼容不同数据库）
            List<Long> userIds = userService.list().stream()
                    .map(com.lab.entity.User::getId)
                    .collect(java.util.stream.Collectors.toList());

            for (Long userId : userIds) {
                calculateAndUpdateActivityScore(userId);
            }

            log.info("所有用户活跃度计算完成，共 {} 个用户", userIds.size());
        } catch (Exception e) {
            log.error("批量计算活跃度失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 计算论文认领的活跃度得分
     * 使用与PublicationController相同的算法
     */
    private int calculatePublicationPoints(Publication publication, Integer authorOrder, Boolean isCorrespondingAuthor) {
        String venue = publication.getVenue();

        // 判断是否是顶刊
        boolean isTop = topVenueService.isTopVenue(venue);

        int baseScore = isTop ? 100 : 50; // 顶刊基础分100，普通期刊50

        // 根据作者顺序和期刊级别计算系数
        double authorCoefficient = getAuthorCoefficient(authorOrder, isTop);

        // 计算基础得分
        int points = (int) (baseScore * authorCoefficient);

        // 如果是通讯作者，额外加分
        if (Boolean.TRUE.equals(isCorrespondingAuthor)) {
            points += isTop ? 50 : 25;
        }

        return points;
    }

    /**
     * 根据作者顺序和期刊级别获取系数
     * 与PublicationController中的实现保持一致
     */
    private double getAuthorCoefficient(Integer authorOrder, boolean isTop) {
        if (authorOrder == null) {
            return isTop ? 5.0 : 4.0; // 默认第一作者系数
        }

        if (isTop) {
            // 顶刊系数 - 第1、第2作者获得大量分数
            switch (authorOrder) {
                case 1:
                    return 5.0;  // 顶刊第1作者：100 × 5.0 = 500分
                case 2:
                    return 4.0;  // 顶刊第2作者：100 × 4.0 = 400分
                default:
                    return 2.0;  // 顶刊第3+作者：100 × 2.0 = 200分
            }
        } else {
            // 普通期刊系数
            switch (authorOrder) {
                case 1:
                    return 4.0;  // 普通第1作者：50 × 4.0 = 200分
                case 2:
                    return 0.8;  // 普通第2作者：50 × 0.8 = 40分
                case 3:
                    return 0.6;  // 普通第3作者：50 × 0.6 = 30分
                default:
                    return 0.4;  // 普通第4+作者：50 × 0.4 = 20分
            }
        }
    }
}
