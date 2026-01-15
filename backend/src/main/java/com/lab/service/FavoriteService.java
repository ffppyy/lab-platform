package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Favorite;
import com.lab.mapper.FavoriteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 收藏服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class FavoriteService extends ServiceImpl<FavoriteMapper, Favorite> {

    /**
     * 添加收藏
     */
    @Transactional
    public boolean addFavorite(Long userId, Long momentId) {
        // 检查是否已收藏
        if (isFavorited(userId, momentId)) {
            return true;
        }
        Favorite favorite = new Favorite();
        favorite.setUserId(userId);
        favorite.setMomentId(momentId);
        return save(favorite);
    }

    /**
     * 取消收藏
     */
    @Transactional
    public boolean removeFavorite(Long userId, Long momentId) {
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId)
               .eq(Favorite::getMomentId, momentId);
        return remove(wrapper);
    }

    /**
     * 检查是否已收藏
     */
    public boolean isFavorited(Long userId, Long momentId) {
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId)
               .eq(Favorite::getMomentId, momentId);
        return count(wrapper) > 0;
    }

    /**
     * 获取用户的收藏列表
     */
    public List<Favorite> getUserFavorites(Long userId) {
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getUserId, userId)
               .orderByDesc(Favorite::getCreatedAt);
        return list(wrapper);
    }

    /**
     * 获取动态的收藏用户ID集合
     */
    public Set<Long> getMomentFavoritedUserIds(Long momentId) {
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getMomentId, momentId);
        return list(wrapper).stream()
                .map(Favorite::getUserId)
                .collect(Collectors.toSet());
    }

    /**
     * 获取动态的收藏数量
     */
    public long getMomentFavoriteCount(Long momentId) {
        LambdaQueryWrapper<Favorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Favorite::getMomentId, momentId);
        return count(wrapper);
    }
}
