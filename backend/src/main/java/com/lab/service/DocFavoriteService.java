package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.DocFavorite;
import com.lab.mapper.DocFavoriteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 文档收藏服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocFavoriteService extends ServiceImpl<DocFavoriteMapper, DocFavorite> {

    /**
     * 添加收藏
     */
    @Transactional
    public boolean addFavorite(Long userId, Long documentId) {
        // 检查是否已收藏
        if (isFavorited(userId, documentId)) {
            return true;
        }
        DocFavorite favorite = new DocFavorite();
        favorite.setUserId(userId);
        favorite.setDocumentId(documentId);
        return save(favorite);
    }

    /**
     * 取消收藏
     */
    @Transactional
    public boolean removeFavorite(Long userId, Long documentId) {
        LambdaQueryWrapper<DocFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocFavorite::getUserId, userId)
               .eq(DocFavorite::getDocumentId, documentId);
        return remove(wrapper);
    }

    /**
     * 检查是否已收藏
     */
    public boolean isFavorited(Long userId, Long documentId) {
        LambdaQueryWrapper<DocFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocFavorite::getUserId, userId)
               .eq(DocFavorite::getDocumentId, documentId);
        return count(wrapper) > 0;
    }

    /**
     * 获取用户的收藏列表
     */
    public List<DocFavorite> getUserFavorites(Long userId) {
        LambdaQueryWrapper<DocFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocFavorite::getUserId, userId)
               .orderByDesc(DocFavorite::getCreatedAt);
        return list(wrapper);
    }

    /**
     * 获取文档的收藏数量
     */
    public long getDocumentFavoriteCount(Long documentId) {
        LambdaQueryWrapper<DocFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocFavorite::getDocumentId, documentId);
        return count(wrapper);
    }
}
