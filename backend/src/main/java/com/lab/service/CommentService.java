package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Comment;
import com.lab.mapper.CommentMapper;
import com.lab.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 评论服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class CommentService extends ServiceImpl<CommentMapper, Comment> {

    private final UserService userService;

    /**
     * 获取动态的所有评论（含用户信息）
     */
    public Map<String, List<Comment>> getMomentComments(Long momentId) {
        // 获取顶级评论
        List<Comment> topLevelComments = getBaseMapper().getTopLevelComments(momentId);

        // 为每条顶级评论获取回复，并填充用户信息
        topLevelComments.forEach(comment -> {
            enrichCommentUserInfo(comment);
            List<Comment> replies = getBaseMapper().getReplies(comment.getId());
            replies.forEach(this::enrichCommentUserInfo);
            comment.setReplyComments(replies);
        });

        return Map.of(
            "topLevel", topLevelComments,
            "all", topLevelComments.stream()
                .flatMap(c -> {
                    List<Comment> combined = java.util.stream.Stream.of(c)
                        .collect(java.util.stream.Collectors.toList());
                    combined.addAll(c.getReplyComments());
                    return combined.stream();
                })
                .collect(Collectors.toList())
        );
    }

    /**
     * 创建评论
     */
    @Transactional
    public Comment createComment(Comment comment) {
        comment.setCreatedAt(java.time.LocalDateTime.now());
        save(comment);
        return comment;
    }

    /**
     * 删除评论
     */
    @Transactional
    public boolean deleteComment(Long commentId, Long userId) {
        Comment comment = getById(commentId);
        if (comment == null) {
            return false;
        }
        // 只有评论作者可以删除
        if (!comment.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除此评论");
        }
        // 删除评论及其所有子评论
        return removeById(commentId);
    }

    /**
     * 填充评论的用户信息
     */
    private void enrichCommentUserInfo(Comment comment) {
        if (comment.getUserId() != null) {
            var user = userService.getById(comment.getUserId());
            if (user != null) {
                comment.setUsername(user.getUsername());
                comment.setRealName(user.getRealName());
            }
        }
        if (comment.getReplyToUserId() != null) {
            var replyToUser = userService.getById(comment.getReplyToUserId());
            if (replyToUser != null) {
                comment.setReplyToUsername(replyToUser.getUsername());
            }
        }
    }
}
