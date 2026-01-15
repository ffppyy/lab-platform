package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Comment;
import com.lab.entity.UserProfile;
import com.lab.mapper.CommentMapper;
import com.lab.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private final UserProfileService userProfileService;

    /**
     * 批量获取多个动态的评论数
     */
    public Map<Long, Integer> getCommentCountMap(List<Long> momentIds) {
        return momentIds.stream()
                .collect(Collectors.toMap(
                        momentId -> momentId,
                        momentId -> getBaseMapper().countByMomentId(momentId)
                ));
    }

    /**
     * 获取动态的所有评论（含用户信息）
     */
    public Map<String, List<Comment>> getMomentComments(Long momentId) {
        System.out.println("开始查询动态 " + momentId + " 的评论");
        // 获取顶级评论
        List<Comment> topLevelComments = getBaseMapper().getTopLevelComments(momentId);
        System.out.println("查询到 " + (topLevelComments != null ? topLevelComments.size() : 0) + " 条顶级评论");

        // 为每条顶级评论递归获取所有回复
        topLevelComments.forEach(comment -> {
            List<Comment> allReplies = getAllRepliesRecursively(comment.getId());
            System.out.println("评论 " + comment.getId() + " 总共有 " + (allReplies != null ? allReplies.size() : 0) + " 条回复（含子回复）");
            comment.setReplyComments(allReplies);
        });

        // 收集所有评论（包括回复）
        List<Comment> allComments = topLevelComments.stream()
                .flatMap(c -> {
                    List<Comment> combined = java.util.stream.Stream.of(c)
                            .collect(java.util.stream.Collectors.toList());
                    combined.addAll(c.getReplyComments());
                    return combined.stream();
                })
                .collect(Collectors.toList());

        System.out.println("总共 " + allComments.size() + " 条评论（含回复）");

        // 批量填充用户信息
        enrichCommentsUserInfo(allComments);

        return Map.of(
                "topLevel", topLevelComments,
                "all", allComments
        );
    }

    /**
     * 递归获取某条评论的所有回复（包括回复的回复），扁平化返回
     */
    private List<Comment> getAllRepliesRecursively(Long parentId) {
        List<Comment> directReplies = getBaseMapper().getReplies(parentId);
        if (directReplies == null || directReplies.isEmpty()) {
            return new java.util.ArrayList<>();
        }

        List<Comment> allReplies = new java.util.ArrayList<>(directReplies);

        // 递归获取每个回复的子回复
        for (Comment reply : directReplies) {
            List<Comment> childReplies = getAllRepliesRecursively(reply.getId());
            allReplies.addAll(childReplies);
        }

        return allReplies;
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
     * 批量填充评论的用户信息
     */
    private void enrichCommentsUserInfo(List<Comment> comments) {
        if (comments == null || comments.isEmpty()) {
            return;
        }

        // 收集所有需要查询的用户ID
        Set<Long> userIds = comments.stream()
                .map(Comment::getUserId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        // 收集被回复的用户ID
        Set<Long> replyToUserIds = comments.stream()
                .map(Comment::getReplyToUserId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        userIds.addAll(replyToUserIds);

        if (userIds.isEmpty()) {
            return;
        }

        // 批量查询用户信息
        List<com.lab.entity.User> users = userService.listByIds(userIds);
        Map<Long, com.lab.entity.User> userMap = users.stream()
                .collect(Collectors.toMap(com.lab.entity.User::getId, u -> u));

        // 批量查询用户资料信息
        List<UserProfile> profiles = userProfileService.list(
                userProfileService.lambdaQuery()
                        .in(UserProfile::getUserId, userIds)
                        .getWrapper()
        );
        Map<Long, UserProfile> profileMap = profiles.stream()
                .collect(Collectors.toMap(UserProfile::getUserId, p -> p));

        // 填充信息
        comments.forEach(comment -> {
            // 填充评论者信息
            if (comment.getUserId() != null) {
                com.lab.entity.User user = userMap.get(comment.getUserId());
                if (user != null) {
                    comment.setUsername(user.getUsername());
                    comment.setRealName(user.getRealName());
                }

                UserProfile profile = profileMap.get(comment.getUserId());
                if (profile != null) {
                    comment.setAvatar(profile.getAvatar());
                }
            }

            // 填充被回复用户信息
            if (comment.getReplyToUserId() != null) {
                com.lab.entity.User replyToUser = userMap.get(comment.getReplyToUserId());
                if (replyToUser != null) {
                    // 优先使用真实姓名，与评论者显示保持一致
                    comment.setReplyToUsername(replyToUser.getRealName() != null
                        ? replyToUser.getRealName()
                        : replyToUser.getUsername());
                }
            }
        });
    }

    /**
     * 获取用户的评论列表（分页）
     */
    public com.baomidou.mybatisplus.core.metadata.IPage<Comment> getUserComments(Long userId, Integer pageNum, Integer pageSize) {
        // 计算偏移量
        int offset = (pageNum - 1) * pageSize;

        // 查询评论列表（SQL已包含用户信息和动态内容）
        List<Comment> comments = getBaseMapper().getUserComments(userId, offset, pageSize);

        // 查询总数
        int total = getBaseMapper().countByUserId(userId);

        // 构造分页结果
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Comment> page =
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize);
        page.setRecords(comments);
        page.setTotal(total);

        return page;
    }
}
