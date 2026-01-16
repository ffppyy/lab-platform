package com.lab.service.impl;

import com.lab.service.ActivityScoreService;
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

    @Override
    public void calculateAndUpdateActivityScore(Long userId) {
        try {
            // 计算活跃度
            // 1. 发表的动态数量：+10分/篇
            Integer momentCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment WHERE user_id = ?",
                    Integer.class,
                    userId
            );
            int momentScore = (momentCount != null ? momentCount : 0) * 10;

            // 2. 收到的评论数量：+5分/条
            Integer receivedCommentsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment_comment mc " +
                            "INNER JOIN moment m ON mc.moment_id = m.id " +
                            "WHERE m.user_id = ?",
                    Integer.class,
                    userId
            );
            int receivedCommentsScore = (receivedCommentsCount != null ? receivedCommentsCount : 0) * 5;

            // 3. 发表的评论数量：+3分/条
            Integer givenCommentsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment_comment WHERE user_id = ?",
                    Integer.class,
                    userId
            );
            int givenCommentsScore = (givenCommentsCount != null ? givenCommentsCount : 0) * 3;

            // 4. 收到的点赞数量：+2分/个
            Integer receivedLikesCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment_like ml " +
                            "INNER JOIN moment m ON ml.moment_id = m.id " +
                            "WHERE m.user_id = ?",
                    Integer.class,
                    userId
            );
            int receivedLikesScore = (receivedLikesCount != null ? receivedLikesCount : 0) * 2;

            // 5. 发出的点赞数量：+1分/个
            Integer givenLikesCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM moment_like WHERE user_id = ?",
                    Integer.class,
                    userId
            );
            int givenLikesScore = (givenLikesCount != null ? givenLikesCount : 0) * 1;

            // 总分
            int totalScore = momentScore + receivedCommentsScore + givenCommentsScore
                    + receivedLikesScore + givenLikesScore;

            // 更新到数据库
            jdbcTemplate.update(
                    "UPDATE user_profile SET activity_score = ? WHERE user_id = ?",
                    totalScore,
                    userId
            );

            log.info("用户 {} 活跃度已更新: {} 分 (动态:{} 收到评论:{} 发表评论:{} 收到点赞:{} 发出点赞:{})",
                    userId, totalScore, momentScore / 10, receivedCommentsCount, givenCommentsCount,
                    receivedLikesCount, givenLikesCount);

        } catch (Exception e) {
            log.error("计算用户 {} 活跃度失败: {}", userId, e.getMessage(), e);
        }
    }

    @Override
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行一次
    public void calculateAllUsersActivityScore() {
        log.info("开始计算所有用户的活跃度...");

        try {
            // 获取所有用户ID
            List<Long> userIds = jdbcTemplate.queryForList(
                    "SELECT id FROM user",
                    Long.class
            );

            for (Long userId : userIds) {
                calculateAndUpdateActivityScore(userId);
            }

            log.info("所有用户活跃度计算完成，共 {} 个用户", userIds.size());
        } catch (Exception e) {
            log.error("批量计算活跃度失败: {}", e.getMessage(), e);
        }
    }
}
