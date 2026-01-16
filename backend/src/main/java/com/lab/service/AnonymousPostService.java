package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.AnonymousPost;
import com.lab.mapper.AnonymousPostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 匿名帖子服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class AnonymousPostService extends ServiceImpl<AnonymousPostMapper, AnonymousPost> {

    /**
     * 分页查询可见帖子
     */
    public IPage<AnonymousPost> getVisiblePosts(String keyword, String type, String sortBy, Integer pageNum, Integer pageSize) {
        Page<AnonymousPost> page = new Page<>(pageNum, pageSize);

        // 排序方式
        boolean isTimeSort = "time".equals(sortBy);

        // 构建查询条件
        LambdaQueryWrapper<AnonymousPost> queryWrapper = new LambdaQueryWrapper<AnonymousPost>()
                .eq(AnonymousPost::getStatus, "visible")
                .eq(type != null && !type.isEmpty(), AnonymousPost::getType, type);

        // 如果有关键词，添加搜索条件
        if (keyword != null && !keyword.trim().isEmpty()) {
            queryWrapper.like(AnonymousPost::getContent, keyword.trim());
        }

        queryWrapper.orderBy(isTimeSort, false, AnonymousPost::getCreatedAt)
                .orderBy(!isTimeSort, false, AnonymousPost::getUpvoteCount);

        return page(page, queryWrapper);
    }

    /**
     * 投票
     */
    public boolean vote(Long postId, Integer voteType) {
        AnonymousPost post = getById(postId);
        if (post == null) {
            return false;
        }

        if (voteType == 1) {
            post.setUpvoteCount(post.getUpvoteCount() + 1);
        } else {
            post.setDownvoteCount(post.getDownvoteCount() + 1);
        }

        return updateById(post);
    }

    /**
     * 举报
     */
    public boolean report(Long postId) {
        AnonymousPost post = getById(postId);
        if (post == null) {
            return false;
        }

        post.setReportCount(post.getReportCount() + 1);

        // 超过5次举报自动隐藏
        if (post.getReportCount() >= 5) {
            post.setStatus("hidden");
        }

        return updateById(post);
    }

    /**
     * 增加评论数
     */
    public void incrementCommentCount(Long postId) {
        AnonymousPost post = getById(postId);
        if (post != null) {
            post.setCommentCount(post.getCommentCount() + 1);
            updateById(post);
        }
    }

    /**
     * 减少评论数
     */
    public void decrementCommentCount(Long postId) {
        AnonymousPost post = getById(postId);
        if (post != null && post.getCommentCount() > 0) {
            post.setCommentCount(post.getCommentCount() - 1);
            updateById(post);
        }
    }
}
