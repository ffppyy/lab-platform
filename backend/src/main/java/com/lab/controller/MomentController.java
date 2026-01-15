package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Comment;
import com.lab.entity.Moment;
import com.lab.service.CommentService;
import com.lab.service.FavoriteService;
import com.lab.service.MomentService;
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

    /**
     * 获取时间线
     */
    @ApiOperation(value = "获取时间线")
    @GetMapping("/timeline")
    public Result<PageResult<Moment>> getTimeline(
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Moment> page = momentService.getTimeline(pageNum, pageSize);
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
    public Result<String> publishMoment(
            @RequestHeader("Authorization") String authorization,
            @RequestBody Moment moment) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 设置当前用户为发布者
        moment.setUserId(userId);

        boolean success = momentService.save(moment);
        return success ? Result.success("发布成功") : Result.error("发布失败");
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
    public Result<String> deleteMoment(@PathVariable Long id) {
        boolean success = momentService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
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

        // 设置评论信息
        comment.setMomentId(momentId);
        comment.setUserId(userId);

        Comment savedComment = commentService.createComment(comment);
        return Result.success("评论成功", savedComment);
    }

    /**
     * 删除评论
     */
    @ApiOperation(value = "删除评论")
    @DeleteMapping("/comments/{commentId}")
    public Result<String> deleteComment(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long commentId) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean success = commentService.deleteComment(commentId, userId);
        return success ? Result.success("删除成功") : Result.error("删除失败");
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
