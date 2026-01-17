package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.MentorGroup;
import com.lab.entity.QuoteComment;
import com.lab.entity.UserProfile;
import com.lab.entity.UserQuote;
import com.lab.entity.UserTimeline;
import com.lab.service.MentorGroupService;
import com.lab.service.NotificationService;
import com.lab.service.QuoteCommentService;
import com.lab.service.TokenService;
import com.lab.service.UserProfileService;
import com.lab.service.UserQuoteService;
import com.lab.service.UserTimelineService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 星际空间控制器
 *
 * @author lab
 */
@Api(tags = "星际空间", description = "星际导师制个人空间")
@RestController
@RequestMapping("/space")
@RequiredArgsConstructor
@CrossOrigin
public class SpaceController {

    private final MentorGroupService mentorGroupService;
    private final UserProfileService userProfileService;
    private final UserQuoteService userQuoteService;
    private final UserTimelineService userTimelineService;
    private final QuoteCommentService quoteCommentService;
    private final TokenService tokenService;
    private final NotificationService notificationService;

    /**
     * 获取星系总览
     */
    @ApiOperation(value = "获取星系总览")
    @GetMapping("/galaxy")
    public Result<List<MentorGroup>> getGalaxy() {
        List<MentorGroup> groups = mentorGroupService.list();

        // 为每个组计算成员数量
        groups.forEach(group -> {
            List<UserProfile> members = mentorGroupService.getGroupMembers(group.getId());
            group.setStudentCount(members.size());
        });

        return Result.success(groups);
    }

    /**
     * 获取导师星球详情
     */
    @ApiOperation(value = "获取导师星球详情")
    @GetMapping("/planet/{groupId}")
    public Result<MentorGroup> getPlanet(@PathVariable Long groupId) {
        MentorGroup group = mentorGroupService.getById(groupId);
        return group != null ? Result.success(group) : Result.notFound("团队不存在");
    }

    /**
     * 获取团队成员列表
     */
    @ApiOperation(value = "获取团队成员列表")
    @GetMapping("/planet/{groupId}/members")
    public Result<List<UserProfile>> getGroupMembers(@PathVariable Long groupId) {
        List<UserProfile> members = mentorGroupService.getGroupMembers(groupId);
        return Result.success(members);
    }

    /**
     * 获取用户个人主页信息
     */
    @ApiOperation(value = "获取用户个人主页")
    @GetMapping("/user/{userId}")
    public Result<UserProfile> getUserProfile(@PathVariable Long userId) {
        UserProfile profile = userProfileService.getByUserId(userId);
        return profile != null ? Result.success(profile) : Result.notFound("用户不存在");
    }

    /**
     * 获取用户语录列表
     */
    @ApiOperation(value = "获取用户语录列表")
    @GetMapping("/user/{userId}/quotes")
    public Result<List<UserQuote>> getUserQuotes(@PathVariable Long userId) {
        List<UserQuote> quotes = userQuoteService.getUserQuotes(userId);
        return Result.success(quotes);
    }

    /**
     * 添加用户语录
     */
    @ApiOperation(value = "添加用户语录")
    @PostMapping("/user/{userId}/quotes")
    public Result<UserQuote> addUserQuote(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long userId,
            @RequestBody UserQuote userQuote) {
        // 从token中解析当前用户ID
        String token = authorization.replace("Bearer ", "");
        Long currentUserId = tokenService.getUserIdFromToken(token);

        // 处理匿名发布
        if (userQuote.getIsAnonymous() != null && userQuote.getIsAnonymous() == 1) {
            // 如果是匿名发布，created_by 设为 0，并生成匿名令牌
            userQuote.setCreatedBy(0L);

            // 如果前端没有提供令牌，生成一个新的
            if (userQuote.getAnonymousToken() == null || userQuote.getAnonymousToken().isEmpty()) {
                userQuote.setAnonymousToken(java.util.UUID.randomUUID().toString());
            }
        } else {
            // 非匿名发布，设置真实创建者ID
            userQuote.setCreatedBy(currentUserId);
            userQuote.setAnonymousToken(null);
        }

        // 设置所属用户
        userQuote.setUserId(userId);
        UserQuote created = userQuoteService.createUserQuote(userQuote);
        return Result.success("添加成功", created);
    }

    /**
     * 获取用户成长轨迹
     */
    @ApiOperation(value = "获取用户成长轨迹")
    @GetMapping("/user/{userId}/timeline")
    public Result<List<UserTimeline>> getUserTimeline(@PathVariable Long userId) {
        List<UserTimeline> timeline = userTimelineService.getUserTimeline(userId);
        return Result.success(timeline);
    }

    /**
     * 添加用户成长轨迹
     */
    @ApiOperation(value = "添加用户成长轨迹")
    @PostMapping("/user/{userId}/timeline")
    public Result<UserTimeline> addUserTimeline(
            @PathVariable Long userId,
            @RequestBody UserTimeline timeline) {
        timeline.setUserId(userId);
        UserTimeline created = userTimelineService.createUserTimeline(timeline);
        return Result.success("添加成功", created);
    }

    /**
     * 更新用户成长轨迹
     */
    @ApiOperation(value = "更新用户成长轨迹")
    @PutMapping("/user/{userId}/timeline/{timelineId}")
    public Result<Void> updateUserTimeline(
            @PathVariable Long userId,
            @PathVariable Long timelineId,
            @RequestBody UserTimeline timeline) {
        timeline.setId(timelineId);
        timeline.setUserId(userId);
        boolean success = userTimelineService.updateById(timeline);
        return success ? Result.success("更新成功", null) : Result.error("更新失败");
    }

    /**
     * 删除用户成长轨迹
     */
    @ApiOperation(value = "删除用户成长轨迹")
    @DeleteMapping("/user/{userId}/timeline/{timelineId}")
    public Result<Void> deleteUserTimeline(
            @PathVariable Long userId,
            @PathVariable Long timelineId) {
        boolean success = userTimelineService.deleteUserTimeline(userId, timelineId);
        return success ? Result.success("删除成功", null) : Result.error("删除失败，无权限");
    }

    // ==================== 语录评论相关接口 ====================

    /**
     * 获取语录的评论列表
     */
    @ApiOperation(value = "获取语录的评论列表")
    @GetMapping("/user/{userId}/quotes/{quoteId}/comments")
    public Result<List<QuoteComment>> getQuoteComments(@PathVariable Long quoteId) {
        Map<String, List<QuoteComment>> comments = quoteCommentService.getQuoteComments(quoteId);
        return Result.success(comments.get("topLevel"));
    }

    /**
     * 批量获取语录的评论数
     */
    @ApiOperation(value = "批量获取语录的评论数")
    @PostMapping("/quotes/comments/count")
    public Result<Map<Long, Integer>> getQuoteCommentCounts(@RequestBody Map<String, Object> payload) {
        @SuppressWarnings("unchecked")
        List<Object> quoteIdsObj = (List<Object>) payload.get("quoteIds");

        if (quoteIdsObj == null || quoteIdsObj.isEmpty()) {
            return Result.success(new HashMap<>());
        }

        // 转换为Long列表
        List<Long> quoteIds = quoteIdsObj.stream()
                .filter(id -> id != null)
                .map(id -> {
                    if (id instanceof Number) {
                        return ((Number) id).longValue();
                    }
                    return null;
                })
                .filter(id -> id != null)
                .collect(Collectors.toList());

        Map<Long, Integer> countMap = quoteCommentService.getCommentCountMap(quoteIds);
        return Result.success(countMap);
    }

    /**
     * 添加语录评论
     */
    @ApiOperation(value = "添加语录评论")
    @PostMapping("/user/{userId}/quotes/{quoteId}/comments")
    public Result<QuoteComment> addQuoteComment(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long quoteId,
            @PathVariable Long userId,
            @RequestBody QuoteComment comment) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long currentUserId = tokenService.getUserIdFromToken(token);

        // 处理匿名评论
        if (comment.getIsAnonymous() != null && comment.getIsAnonymous() == 1) {
            // 如果是匿名评论，user_id 设为 0，并生成匿名令牌
            comment.setUserId(0L);

            // 如果前端没有提供令牌，生成一个新的
            if (comment.getAnonymousToken() == null || comment.getAnonymousToken().isEmpty()) {
                comment.setAnonymousToken(java.util.UUID.randomUUID().toString());
            }
        } else {
            // 非匿名评论，设置真实用户ID
            comment.setUserId(currentUserId);
            comment.setAnonymousToken(null);
        }

        // 设置评论信息
        comment.setQuoteId(quoteId);

        QuoteComment savedComment = quoteCommentService.createComment(comment);
        if (savedComment != null) {
            // 如果是非匿名评论且不是自己评论自己的语录，创建通知
            if ((comment.getIsAnonymous() == null || comment.getIsAnonymous() != 1)
                && !userId.equals(currentUserId)) {
                UserQuote quote = userQuoteService.getById(quoteId);
                if (quote != null) {
                    String sourceContent = quote.getContent();
                    if (sourceContent != null && sourceContent.length() > 50) {
                        sourceContent = sourceContent.substring(0, 50) + "...";
                    }
                    notificationService.createReplyNotification(
                        userId,
                        currentUserId,
                        "quote",
                        quoteId,
                        sourceContent
                    );
                }
            }
            return Result.success("评论成功", savedComment);
        }
        return Result.error("评论失败");
    }

    /**
     * 删除语录评论
     */
    @ApiOperation(value = "删除语录评论")
    @DeleteMapping("/quotes/comments/{commentId}")
    public Result<Map<String, Object>> deleteQuoteComment(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long commentId,
            @RequestHeader(value = "X-Anonymous-Token", required = false) String anonymousToken) {
        // 获取评论信息
        QuoteComment comment = quoteCommentService.getById(commentId);
        if (comment == null) {
            return Result.error("评论不存在");
        }

        // 判断是否是匿名评论
        if (comment.getIsAnonymous() != null && comment.getIsAnonymous() == 1) {
            // 匿名评论：验证匿名令牌
            if (anonymousToken == null || !anonymousToken.equals(comment.getAnonymousToken())) {
                return Result.error("无权删除此评论");
            }

            // 直接删除（跳过 Service 层的权限验证）
            boolean success = quoteCommentService.removeById(commentId);
            if (success) {
                Map<String, Object> data = new HashMap<>();
                data.put("deletedCount", 1);
                return Result.success("删除成功", data);
            }
            return Result.error("删除失败");
        } else {
            // 非匿名评论：使用原有的权限验证逻辑
            String token = authorization.replace("Bearer ", "");
            Long userId = tokenService.getUserIdFromToken(token);

            int deletedCount = quoteCommentService.deleteComment(commentId, userId);
            if (deletedCount > 0) {
                Map<String, Object> data = new HashMap<>();
                data.put("deletedCount", deletedCount);
                return Result.success("删除成功", data);
            } else {
                return Result.error("删除失败");
            }
        }
    }
}
