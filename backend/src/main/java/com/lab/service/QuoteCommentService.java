package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.QuoteComment;
import com.lab.entity.UserProfile;
import com.lab.mapper.QuoteCommentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 语录评论服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class QuoteCommentService extends ServiceImpl<QuoteCommentMapper, QuoteComment> {

    private final UserService userService;
    private final UserProfileService userProfileService;

    /**
     * 批量获取多个语录的评论数
     */
    public Map<Long, Integer> getCommentCountMap(List<Long> quoteIds) {
        return quoteIds.stream()
                .collect(Collectors.toMap(
                        quoteId -> quoteId,
                        quoteId -> getBaseMapper().countByQuoteId(quoteId)
                ));
    }

    /**
     * 获取语录的所有评论（含用户信息）
     */
    public Map<String, List<QuoteComment>> getQuoteComments(Long quoteId) {
        System.out.println("开始查询语录 " + quoteId + " 的评论");
        // 获取顶级评论
        List<QuoteComment> topLevelComments = getBaseMapper().getTopLevelComments(quoteId);
        System.out.println("查询到 " + (topLevelComments != null ? topLevelComments.size() : 0) + " 条顶级评论");

        // 为每条顶级评论递归获取所有回复
        topLevelComments.forEach(comment -> {
            List<QuoteComment> allReplies = getAllRepliesRecursively(comment.getId());
            System.out.println("评论 " + comment.getId() + " 总共有 " + (allReplies != null ? allReplies.size() : 0) + " 条回复（含子回复）");
            comment.setReplyComments(allReplies);
        });

        // 收集所有评论（包括回复）
        List<QuoteComment> allComments = topLevelComments.stream()
                .flatMap(c -> {
                    List<QuoteComment> combined = Stream.of(c)
                            .collect(Collectors.toList());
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
    private List<QuoteComment> getAllRepliesRecursively(Long parentId) {
        List<QuoteComment> directReplies = getBaseMapper().getReplies(parentId);
        if (directReplies == null || directReplies.isEmpty()) {
            return new ArrayList<>();
        }

        List<QuoteComment> allReplies = new ArrayList<>(directReplies);

        // 递归获取每个回复的子回复
        for (QuoteComment reply : directReplies) {
            List<QuoteComment> childReplies = getAllRepliesRecursively(reply.getId());
            allReplies.addAll(childReplies);
        }

        return allReplies;
    }

    /**
     * 创建评论
     */
    @Transactional
    public QuoteComment createComment(QuoteComment comment) {
        comment.setCreatedAt(java.time.LocalDateTime.now());
        save(comment);
        return comment;
    }

    /**
     * 删除评论（级联删除所有子评论）
     */
    @Transactional
    public int deleteComment(Long commentId, Long userId) {
        QuoteComment comment = getById(commentId);
        if (comment == null) {
            return 0;
        }
        // 只有评论作者可以删除
        if (!comment.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除此评论");
        }

        // 递归获取所有子评论ID
        List<Long> allCommentIds = new ArrayList<>();
        allCommentIds.add(commentId);
        collectChildCommentIds(commentId, allCommentIds);

        // 批量删除所有评论
        boolean success = removeByIds(allCommentIds);

        return success ? allCommentIds.size() : 0;
    }

    /**
     * 递归收集所有子评论ID
     */
    private void collectChildCommentIds(Long parentId, List<Long> commentIds) {
        List<QuoteComment> children = getBaseMapper().getReplies(parentId);
        if (children != null && !children.isEmpty()) {
            for (QuoteComment child : children) {
                commentIds.add(child.getId());
                collectChildCommentIds(child.getId(), commentIds);
            }
        }
    }

    /**
     * 批量填充评论的用户信息
     */
    private void enrichCommentsUserInfo(List<QuoteComment> comments) {
        if (comments == null || comments.isEmpty()) {
            return;
        }

        // 收集所有需要查询的用户ID（排除匿名的评论）
        Set<Long> userIds = comments.stream()
                .filter(c -> c.getIsAnonymous() == null || c.getIsAnonymous() != 1) // 不是匿名的才查询
                .map(QuoteComment::getUserId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        // 收集被回复的用户ID（只收集非匿名的）
        Set<Long> replyToUserIds = comments.stream()
                .filter(c -> c.getParentId() != null && c.getParentId() != 0) // 只处理回复
                .map(QuoteComment::getParentId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        // 批量查询父评论的匿名状态
        final Map<Long, Integer> parentAnonymityMap;
        if (!replyToUserIds.isEmpty()) {
            List<QuoteComment> parentComments = getBaseMapper().getCommentsAnonymity(new ArrayList<>(replyToUserIds));
            parentAnonymityMap = parentComments.stream()
                    .collect(Collectors.toMap(QuoteComment::getId, QuoteComment::getIsAnonymous));
        } else {
            parentAnonymityMap = new HashMap<>();
        }

        // 只查询非匿名父评论的用户ID
        for (QuoteComment comment : comments) {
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
            userMap = new HashMap<>();
            profileMap = new HashMap<>();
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
    public com.baomidou.mybatisplus.core.metadata.IPage<QuoteComment> getUserComments(Long userId, Integer pageNum, Integer pageSize) {
        // 计算偏移量
        int offset = (pageNum - 1) * pageSize;

        // 查询评论列表（SQL已包含用户信息和语录内容）
        List<QuoteComment> comments = getBaseMapper().getUserComments(userId, offset, pageSize);

        // 查询总数
        int total = getBaseMapper().countByUserId(userId);

        // 构造分页结果
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<QuoteComment> page =
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize);
        page.setRecords(comments);
        page.setTotal(total);

        return page;
    }
}
