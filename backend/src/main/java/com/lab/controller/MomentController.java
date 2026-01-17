package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Comment;
import com.lab.entity.Moment;
import com.lab.service.ActivityScoreService;
import com.lab.service.CommentService;
import com.lab.service.FavoriteService;
import com.lab.service.MomentService;
import com.lab.service.NotificationService;
import com.lab.service.TokenService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 动态控制器
 *
 * @author lab
 */
@Api(tags = "动态", description = "实验室动态墙")
@RestController
@RequestMapping("/moment")
@RequiredArgsConstructor
@CrossOrigin
public class MomentController {

    private final MomentService momentService;
    private final TokenService tokenService;
    private final CommentService commentService;
    private final FavoriteService favoriteService;
    private final ActivityScoreService activityScoreService;
    private final NotificationService notificationService;

    /**
     * 获取时间线
     */
    @ApiOperation(value = "获取时间线")
    @GetMapping("/timeline")
    public Result<PageResult<Moment>> getTimeline(
            @ApiParam(value = "关键词") @RequestParam(required = false) String keyword,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Moment> page = momentService.getTimeline(keyword, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取用户动态
     */
    @ApiOperation(value = "获取用户动态")
    @GetMapping("/user/{userId}")
    public Result<PageResult<Moment>> getUserMoments(
            @PathVariable Long userId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Moment> page = momentService.getUserMoments(userId, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取话题动态
     */
    @ApiOperation(value = "获取话题动态")
    @GetMapping("/topic/{topic}")
    public Result<PageResult<Moment>> getTopicMoments(
            @PathVariable String topic,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Moment> page = momentService.getTopicMoments(topic, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 发布动态
     */
    @ApiOperation(value = "发布动态")
    @PostMapping
    public Result<Moment> publishMoment(
            @RequestHeader("Authorization") String authorization,
            @RequestBody Moment moment) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 处理匿名发布
        if (moment.getIsAnonymous() != null && moment.getIsAnonymous() == 1) {
            // 如果是匿名发布，user_id 设为 0，并生成匿名令牌
            moment.setUserId(0L);

            // 如果前端没有提供令牌，生成一个新的
            if (moment.getAnonymousToken() == null || moment.getAnonymousToken().isEmpty()) {
                moment.setAnonymousToken(java.util.UUID.randomUUID().toString());
            }
        } else {
            // 非匿名发布，设置真实用户ID
            moment.setUserId(userId);
            moment.setAnonymousToken(null);
        }

        boolean success = momentService.save(moment);
        if (success) {
            // 发布成功后，立即更新用户活跃度（只有非匿名才更新）
            if (moment.getIsAnonymous() == null || moment.getIsAnonymous() != 1) {
                activityScoreService.calculateAndUpdateActivityScore(userId);
            }
            return Result.success("发布成功", moment);
        }
        return Result.error("发布失败");
    }

    /**
     * 获取动态详情
     */
    @ApiOperation(value = "获取动态详情")
    @GetMapping("/{id}")
    public Result<Moment> getMoment(@PathVariable Long id) {
        Moment moment = momentService.getById(id);
        return moment != null ? Result.success(moment) : Result.notFound("动态不存在");
    }

    /**
     * 删除动态
     */
    @ApiOperation(value = "删除动态")
    @DeleteMapping("/{id}")
    public Result<String> deleteMoment(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorization,
            @RequestHeader(value = "X-Anonymous-Token", required = false) String anonymousToken) {
        // 获取动态信息
        Moment moment = momentService.getById(id);
        if (moment == null) {
            return Result.error("动态不存在");
        }

        // 判断是否是匿名动态
        if (moment.getIsAnonymous() != null && moment.getIsAnonymous() == 1) {
            // 匿名动态：验证匿名令牌
            if (anonymousToken == null || !anonymousToken.equals(moment.getAnonymousToken())) {
                return Result.error("无权删除此动态");
            }
        } else {
            // 非匿名动态：验证用户身份
            String token = authorization.replace("Bearer ", "");
            Long userId = tokenService.getUserIdFromToken(token);

            if (!moment.getUserId().equals(userId)) {
                return Result.error("无权删除此动态");
            }

            // 删除动态成功后，重新计算动态作者的活跃度
            // （删除动态会减少10分，同时会影响该动态的点赞和评论数）
            activityScoreService.calculateAndUpdateActivityScore(moment.getUserId());
        }

        boolean success = momentService.removeById(id);
        if (success) {
            // 注意：这里还需要重新计算所有评论过和点赞过该动态的用户的活跃度
            // 但为了性能考虑，可以依赖定时任务，或者只更新作者

            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }

    // ==================== 评论相关接口 ====================

    /**
     * 获取动态的评论列表
     */
    @ApiOperation(value = "获取动态的评论列表")
    @GetMapping("/{momentId}/comments")
    public Result<List<Comment>> getMomentComments(@PathVariable Long momentId) {
        System.out.println("获取动态 " + momentId + " 的评论");
        Map<String, List<Comment>> comments = commentService.getMomentComments(momentId);
        List<Comment> topLevelComments = comments.get("topLevel");
        System.out.println("查询到 " + (topLevelComments != null ? topLevelComments.size() : 0) + " 条顶级评论");
        return Result.success(topLevelComments);
    }

    /**
     * 批量获取动态的评论数
     */
    @ApiOperation(value = "批量获取动态的评论数")
    @PostMapping("/comments/count")
    public Result<Map<Long, Integer>> getCommentCounts(@RequestBody Map<String, Object> payload) {
        @SuppressWarnings("unchecked")
        List<Object> momentIdsObj = (List<Object>) payload.get("momentIds");

        if (momentIdsObj == null || momentIdsObj.isEmpty()) {
            return Result.success(new java.util.HashMap<>());
        }

        // 转换为Long列表
        List<Long> momentIds = momentIdsObj.stream()
                .filter(id -> id != null)
                .map(id -> {
                    if (id instanceof Number) {
                        return ((Number) id).longValue();
                    }
                    return null;
                })
                .filter(id -> id != null)
                .collect(java.util.stream.Collectors.toList());

        Map<Long, Integer> countMap = commentService.getCommentCountMap(momentIds);
        return Result.success(countMap);
    }

    /**
     * 添加评论
     */
    @ApiOperation(value = "添加评论")
    @PostMapping("/{momentId}/comments")
    public Result<Comment> addComment(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long momentId,
            @RequestBody Comment comment) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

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
            comment.setUserId(userId);
            comment.setAnonymousToken(null);
        }

        // 设置评论信息
        comment.setMomentId(momentId);

        Comment savedComment = commentService.createComment(comment);
        if (savedComment != null) {
            // 评论成功后，更新活跃度（只有非匿名评论才更新）
            if (comment.getIsAnonymous() == null || comment.getIsAnonymous() != 1) {
                // 1. 更新评论者的活跃度（+3分，发表评论）
                activityScoreService.calculateAndUpdateActivityScore(userId);
            }

            // 2. 更新动态作者的活跃度（+5分，收到评论）
            Moment moment = momentService.getById(momentId);
            if (moment != null && moment.getUserId() != null && moment.getUserId() != 0L) {
                activityScoreService.calculateAndUpdateActivityScore(moment.getUserId());

                // 3. 如果是非匿名评论且不是自己评论自己的动态，创建通知
                if ((comment.getIsAnonymous() == null || comment.getIsAnonymous() != 1)
                    && !moment.getUserId().equals(userId)) {
                    String sourceContent = moment.getContent();
                    if (sourceContent != null && sourceContent.length() > 50) {
                        sourceContent = sourceContent.substring(0, 50) + "...";
                    }
                    notificationService.createReplyNotification(
                        moment.getUserId(),
                        userId,
                        "moment",
                        momentId,
                        sourceContent
                    );
                }
            }

            return Result.success("评论成功", savedComment);
        }
        return Result.error("评论失败");
    }

    /**
     * 删除评论
     */
    @ApiOperation(value = "删除评论")
    @DeleteMapping("/comments/{commentId}")
    public Result<String> deleteComment(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long commentId,
            @RequestHeader(value = "X-Anonymous-Token", required = false) String anonymousToken) {
        // 获取评论信息
        Comment comment = commentService.getById(commentId);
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
            boolean success = commentService.removeById(commentId);
            if (success) {
                // 删除评论成功后，重新计算动态作者的活跃度
                Moment moment = momentService.getById(comment.getMomentId());
                if (moment != null && moment.getUserId() != null && moment.getUserId() != 0L) {
                    activityScoreService.calculateAndUpdateActivityScore(moment.getUserId());
                }

                return Result.success("删除成功");
            }
            return Result.error("删除失败");
        } else {
            // 非匿名评论：使用原有的权限验证逻辑
            String token = authorization.replace("Bearer ", "");
            Long userId = tokenService.getUserIdFromToken(token);

            boolean success = commentService.deleteComment(commentId, userId);
            if (success) {
                // 删除评论成功后，重新计算活跃度
                // 1. 更新评论者的活跃度（-3分，删除了评论）
                activityScoreService.calculateAndUpdateActivityScore(userId);

                // 2. 更新动态作者的活跃度（-5分，减少了一条收到的评论）
                Moment moment = momentService.getById(comment.getMomentId());
                if (moment != null && moment.getUserId() != null) {
                    activityScoreService.calculateAndUpdateActivityScore(moment.getUserId());
                }

                return Result.success("删除成功");
            }
            return Result.error("删除失败");
        }
    }

    // ==================== 收藏相关接口 ====================

    /**
     * 添加收藏
     */
    @ApiOperation(value = "添加收藏")
    @PostMapping("/{momentId}/favorite")
    public Result<String> addFavorite(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long momentId) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean success = favoriteService.addFavorite(userId, momentId);
        return success ? Result.success("收藏成功") : Result.error("收藏失败");
    }

    /**
     * 取消收藏
     */
    @ApiOperation(value = "取消收藏")
    @DeleteMapping("/{momentId}/favorite")
    public Result<String> removeFavorite(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long momentId) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean success = favoriteService.removeFavorite(userId, momentId);
        return success ? Result.success("取消收藏成功") : Result.error("取消收藏失败");
    }

    /**
     * 检查是否已收藏（批量）
     */
    @ApiOperation(value = "检查是否已收藏（批量）")
    @PostMapping("/favorites/check")
    public Result<Set<Long>> checkFavorited(
            @RequestHeader("Authorization") String authorization,
            @RequestBody Map<String, Object> payload) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 从payload中提取momentIds数组（处理Integer/Long类型转换问题）
        Object momentIdsObj = payload.get("momentIds");
        if (momentIdsObj == null) {
            return Result.success(new java.util.HashSet<>());
        }

        @SuppressWarnings("unchecked")
        List<Object> momentIdsRaw = (List<Object>) momentIdsObj;

        if (momentIdsRaw.isEmpty()) {
            return Result.success(new java.util.HashSet<>());
        }

        // 转换为Long列表并获取所有已收藏的动态ID
        Set<Long> favoritedIds = momentIdsRaw.stream()
                .filter(id -> id != null)
                .map(id -> {
                    if (id instanceof Number) {
                        return ((Number) id).longValue();
                    }
                    return null;
                })
                .filter(momentId -> momentId != null && favoriteService.isFavorited(userId, momentId))
                .collect(java.util.stream.Collectors.toSet());

        return Result.success(favoritedIds);
    }

    /**
     * 获取用户的收藏列表（包含动态详情）
     */
    @ApiOperation(value = "获取用户的收藏列表")
    @GetMapping("/favorites/user/{userId}")
    public Result<PageResult<Moment>> getUserFavorites(
            @PathVariable Long userId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Moment> page = momentService.getUserFavorites(userId, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取用户的评论列表
     */
    @ApiOperation(value = "获取用户的评论列表")
    @GetMapping("/comments/user/{userId}")
    public Result<PageResult<Comment>> getUserComments(
            @PathVariable Long userId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Comment> page = commentService.getUserComments(userId, pageNum, pageSize);
        PageResult<Comment> pageResult = PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        );
        return Result.success(pageResult);
    }
}
