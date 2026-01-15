package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.AnonymousComment;
import com.lab.mapper.AnonymousCommentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 匿名评论服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class AnonymousCommentService extends ServiceImpl<AnonymousCommentMapper, AnonymousComment> {

    /**
     * 获取帖子的所有评论（含回复）
     */
    public List<AnonymousComment> getCommentsByPostId(Long postId) {
        // 获取顶级评论
        List<AnonymousComment> topLevelComments = baseMapper.getTopLevelComments(postId);

        // 为每条顶级评论递归获取所有回复
        topLevelComments.forEach(comment -> {
            List<AnonymousComment> allReplies = getAllRepliesRecursively(comment.getId());
            comment.setReplyComments(allReplies);
        });

        return topLevelComments;
    }

    /**
     * 递归获取某条评论的所有回复（包括回复的回复），扁平化返回
     */
    private List<AnonymousComment> getAllRepliesRecursively(Long parentId) {
        List<AnonymousComment> directReplies = baseMapper.getReplies(parentId);
        if (directReplies == null || directReplies.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        List<AnonymousComment> allReplies = new java.util.ArrayList<>(directReplies);

        // 递归获取每个回复的子回复
        for (AnonymousComment reply : directReplies) {
            List<AnonymousComment> childReplies = getAllRepliesRecursively(reply.getId());
            allReplies.addAll(childReplies);
        }

        return allReplies;
    }
}
