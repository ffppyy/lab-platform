package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.AnonymousFavorite;
import com.lab.mapper.AnonymousFavoriteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 匿名树洞收藏服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class AnonymousFavoriteService extends ServiceImpl<AnonymousFavoriteMapper, AnonymousFavorite> {

    /**
     * 添加收藏
     */
    @Transactional
    public boolean addFavorite(Long userId, Long postId) {
        // 检查是否已收藏
        if (isFavorited(userId, postId)) {
            return true;
        }
        AnonymousFavorite favorite = new AnonymousFavorite();
        favorite.setUserId(userId);
        favorite.setPostId(postId);
        return save(favorite);
    }

    /**
     * 取消收藏
     */
    @Transactional
    public boolean removeFavorite(Long userId, Long postId) {
        LambdaQueryWrapper<AnonymousFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AnonymousFavorite::getUserId, userId)
               .eq(AnonymousFavorite::getPostId, postId);
        return remove(wrapper);
    }

    /**
     * 检查是否已收藏
     */
    public boolean isFavorited(Long userId, Long postId) {
        LambdaQueryWrapper<AnonymousFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AnonymousFavorite::getUserId, userId)
               .eq(AnonymousFavorite::getPostId, postId);
        return count(wrapper) > 0;
    }

    /**
     * 获取用户的收藏列表
     */
    public List<AnonymousFavorite> getUserFavorites(Long userId) {
        LambdaQueryWrapper<AnonymousFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AnonymousFavorite::getUserId, userId)
               .orderByDesc(AnonymousFavorite::getCreatedAt);
        return list(wrapper);
    }

    /**
     * 获取帖子的收藏用户ID集合
     */
    public Set<Long> getPostFavoritedUserIds(Long postId) {
        LambdaQueryWrapper<AnonymousFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AnonymousFavorite::getPostId, postId);
        return list(wrapper).stream()
                .map(AnonymousFavorite::getUserId)
                .collect(Collectors.toSet());
    }

    /**
     * 获取帖子的收藏数量
     */
    public long getPostFavoriteCount(Long postId) {
        LambdaQueryWrapper<AnonymousFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AnonymousFavorite::getPostId, postId);
        return count(wrapper);
    }
}
