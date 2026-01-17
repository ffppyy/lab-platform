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

        // 收集所有需要查询的用户ID（排除匿名的评论）
        Set<Long> userIds = comments.stream()
                .filter(c -> c.getIsAnonymous() == null || c.getIsAnonymous() != 1) // 不是匿名的才查询
                .map(Comment::getUserId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        // 收集被回复的用户ID（只收集非匿名的）
        Set<Long> replyToUserIds = comments.stream()
                .filter(c -> c.getParentId() != null && c.getParentId() != 0) // 只处理回复
                .map(Comment::getParentId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        // 批量查询父评论的匿名状态
        final Map<Long, Integer> parentAnonymityMap;
        if (!replyToUserIds.isEmpty()) {
            List<Comment> parentComments = getBaseMapper().getCommentsAnonymity(new java.util.ArrayList<>(replyToUserIds));
            parentAnonymityMap = parentComments.stream()
                    .collect(Collectors.toMap(Comment::getId, Comment::getIsAnonymous));
        } else {
            parentAnonymityMap = new java.util.HashMap<>();
        }

        // 只查询非匿名父评论的用户ID
        for (Comment comment : comments) {
            if (comment.getParentId() != null && comment.getParentId() != 0) {
                Integer parentIsAnonymous = parentAnonymityMap.get(comment.getParentId());
                // 只有当父评论非匿名时，才将被回复用户加入查询列表
                if (parentIsAnonymous == null || parentIsAnonymous != 1) {
                    if (comment.getReplyToUserId() != null) {
                        userIds.add(comment.getReplyToUserId());
                    }
                }
            }
        }

        // 批量查询用户信息
        final Map<Long, com.lab.entity.User> userMap;
        final Map<Long, UserProfile> profileMap;

        if (!userIds.isEmpty()) {
            List<com.lab.entity.User> users = userService.listByIds(userIds);
            userMap = users.stream()
                    .collect(Collectors.toMap(com.lab.entity.User::getId, u -> u));

            // 批量查询用户资料信息
            List<UserProfile> profiles = userProfileService.list(
                    userProfileService.lambdaQuery()
                            .in(UserProfile::getUserId, userIds)
                            .getWrapper()
            );
            profileMap = profiles.stream()
                    .collect(Collectors.toMap(UserProfile::getUserId, p -> p));
        } else {
            userMap = new java.util.HashMap<>();
            profileMap = new java.util.HashMap<>();
        }

        // 填充信息
        comments.forEach(comment -> {
            // 处理匿名评论
            if (comment.getIsAnonymous() != null && comment.getIsAnonymous() == 1) {
                comment.setUsername("匿名用户");
                comment.setRealName("匿名用户");
                comment.setAvatar(null);
            } else {
                // 填充评论者信息
                if (comment.getUserId() != null) {
                    com.lab.entity.User user = userMap.get(comment.getUserId());
                    if (user != null) {
                        comment.setUsername(user.getUsername());
                        comment.setNickname(user.getNickname());
                        comment.setRealName(user.getRealName());
                    }

                    UserProfile profile = profileMap.get(comment.getUserId());
                    if (profile != null) {
                        comment.setAvatar(profile.getAvatar());
                    }
                }
            }

            // 填充被回复用户信息（需要检查父评论是否匿名）
            if (comment.getReplyToUserId() != null && comment.getParentId() != null && comment.getParentId() != 0) {
                Integer parentIsAnonymous = parentAnonymityMap.get(comment.getParentId());
                // 如果父评论是匿名的，显示"匿名用户"
                if (parentIsAnonymous != null && parentIsAnonymous == 1) {
                    comment.setReplyToUsername("匿名用户");
                } else {
                    // 父评论非匿名，显示昵称
                    com.lab.entity.User replyToUser = userMap.get(comment.getReplyToUserId());
                    if (replyToUser != null) {
                        // 优先使用昵称，与评论者显示保持一致
                        comment.setReplyToUsername(replyToUser.getNickname() != null
                            ? replyToUser.getNickname()
                            : replyToUser.getUsername());
                    }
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
