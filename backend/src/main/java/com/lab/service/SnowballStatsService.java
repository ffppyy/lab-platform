package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.entity.SnowballStats;
import com.lab.mapper.SnowballStatsMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 打雪仗游戏统计服务
 *
 * @author lab
 */
@Slf4j
@Service
public class SnowballStatsService {

    @Resource
    private SnowballStatsMapper snowballStatsMapper;

    /**
     * 获取用户统计数据
     */
    public SnowballStats getByUserId(Long userId) {
        LambdaQueryWrapper<SnowballStats> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SnowballStats::getUserId, userId);
        SnowballStats stats = snowballStatsMapper.selectOne(wrapper);
        if (stats == null) {
            // 创建新的统计数据
            stats = new SnowballStats();
            stats.setUserId(userId);
            stats.setTotalGames(0);
            stats.setWins(0);
            stats.setLosses(0);
            stats.setDraws(0);
            stats.setWinRate(BigDecimal.ZERO);
            stats.setCurrentStreak(0);
            stats.setMaxStreak(0);
            stats.setTotalDamageDealt(0);
            stats.setTotalDamageTaken(0);
            stats.setTotalSnowballsThrown(0);
            stats.setTotalSnowballsHit(0);
            stats.setHitRate(BigDecimal.ZERO);
            try {
                snowballStatsMapper.insert(stats);
            } catch (DuplicateKeyException e) {
                // 并发情况下，可能已被其他线程插入，重新查询
                stats = snowballStatsMapper.selectOne(wrapper);
            }
        }
        return stats;
    }

    /**
     * 记录游戏结果
     */
    public void recordGameResult(Long userId, String result, Integer damageDealt, Integer damageTaken,
                                 Integer snowballsThrown, Integer snowballsHit) {
        SnowballStats stats = getByUserId(userId);

        stats.setTotalGames(stats.getTotalGames() + 1);
        stats.setTotalDamageDealt(stats.getTotalDamageDealt() + damageDealt);
        stats.setTotalDamageTaken(stats.getTotalDamageTaken() + damageTaken);
        stats.setTotalSnowballsThrown(stats.getTotalSnowballsThrown() + snowballsThrown);
        stats.setTotalSnowballsHit(stats.getTotalSnowballsHit() + snowballsHit);

        if ("win".equals(result)) {
            stats.setWins(stats.getWins() + 1);
            int newStreak = stats.getCurrentStreak() > 0 ? stats.getCurrentStreak() + 1 : 1;
            stats.setCurrentStreak(newStreak);
            if (stats.getMaxStreak() == null || newStreak > stats.getMaxStreak()) {
                stats.setMaxStreak(newStreak);
            }
        } else if ("lose".equals(result)) {
            stats.setLosses(stats.getLosses() + 1);
            int newStreak = stats.getCurrentStreak() < 0 ? stats.getCurrentStreak() - 1 : -1;
            stats.setCurrentStreak(newStreak);
        } else if ("draw".equals(result)) {
            stats.setDraws(stats.getDraws() + 1);
            // 平局不影响连胜
        }

        // 计算胜率
        if (stats.getTotalGames() > 0) {
            BigDecimal winRate = BigDecimal.valueOf(stats.getWins())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(stats.getTotalGames()), 2, RoundingMode.HALF_UP);
            stats.setWinRate(winRate);
        }

        // 计算命中率
        if (stats.getTotalSnowballsThrown() > 0) {
            BigDecimal hitRate = BigDecimal.valueOf(stats.getTotalSnowballsHit())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(stats.getTotalSnowballsThrown()), 2, RoundingMode.HALF_UP);
            stats.setHitRate(hitRate);
        }

        snowballStatsMapper.updateById(stats);
        log.info("记录游戏结果: userId={}, result={}, totalGames={}, winRate={}",
                userId, result, stats.getTotalGames(), stats.getWinRate());
    }
}
