package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.UserPublication;
import com.lab.mapper.UserPublicationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * UserPublication Service
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class UserPublicationService extends ServiceImpl<UserPublicationMapper, UserPublication> {

    /**
     * 获取用户的论文关联列表
     */
    public List<UserPublication> getUserPublications(Long userId) {
        return lambdaQuery()
                .eq(UserPublication::getUserId, userId)
                .orderByAsc(UserPublication::getAuthorOrder)
                .list();
    }

    /**
     * 获取用户的第一作者论文数
     */
    public long countFirstAuthorPapers(Long userId) {
        return lambdaQuery()
                .eq(UserPublication::getUserId, userId)
                .eq(UserPublication::getIsFirstAuthor, true)
                .count();
    }

    /**
     * 获取用户的通讯作者论文数
     */
    public long countCorrespondingAuthorPapers(Long userId) {
        return lambdaQuery()
                .eq(UserPublication::getUserId, userId)
                .eq(UserPublication::getIsCorrespondingAuthor, true)
                .count();
    }

    /**
     * 根据论文ID获取关联的所有用户ID
     */
    public Set<Long> getUserIdsByPublicationId(Long publicationId) {
        return lambdaQuery()
                .eq(UserPublication::getPublicationId, publicationId)
                .list()
                .stream()
                .map(UserPublication::getUserId)
                .collect(Collectors.toSet());
    }

    /**
     * 检查用户是否关联到该论文
     */
    public boolean isUserLinkedToPublication(Long userId, Long publicationId) {
        return lambdaQuery()
                .eq(UserPublication::getUserId, userId)
                .eq(UserPublication::getPublicationId, publicationId)
                .count() > 0;
    }
}
