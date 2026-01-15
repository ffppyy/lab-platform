package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.MomentReaction;
import com.lab.mapper.MomentReactionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * 动态表情反应服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class MomentReactionService extends ServiceImpl<MomentReactionMapper, MomentReaction> {

    /**
     * 获取动态的表情反应统计
     */
    public List<Map<String, Object>> getReactionStats(Long momentId) {
        return baseMapper.getReactionStats(momentId);
    }

    /**
     * 获取用户对动态的反应
     */
    public MomentReaction getUserReaction(Long momentId, Long userId) {
        return baseMapper.getUserReaction(momentId, userId);
    }

    /**
     * 添加或移除反应（切换模式）
     */
    @Transactional
    public boolean toggleReaction(Long momentId, Long userId, String reactionType) {
        // 查找用户是否已经有反应
        MomentReaction existing = baseMapper.getUserReaction(momentId, userId);

        if (existing != null) {
            // 如果是同一种反应，则删除（取消反应）
            if (existing.getReactionType().equals(reactionType)) {
                return removeById(existing.getId());
            } else {
                // 如果是不同的反应，更新反应类型
                existing.setReactionType(reactionType);
                return updateById(existing);
            }
        } else {
            // 没有反应，创建新反应
            MomentReaction reaction = new MomentReaction();
            reaction.setMomentId(momentId);
            reaction.setUserId(userId);
            reaction.setReactionType(reactionType);
            return save(reaction);
        }
    }

    /**
     * 移除反应
     */
    @Transactional
    public boolean removeReaction(Long momentId, Long userId) {
        MomentReaction reaction = baseMapper.getUserReaction(momentId, userId);
        if (reaction != null) {
            return removeById(reaction.getId());
        }
        return false;
    }

    /**
     * 获取动态的所有反应（带用户信息）
     */
    public List<MomentReaction> getMomentReactions(Long momentId) {
        return baseMapper.getMomentReactions(momentId);
    }
}
