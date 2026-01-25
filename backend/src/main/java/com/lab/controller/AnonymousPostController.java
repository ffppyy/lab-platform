package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.AnonymousFavorite;
import com.lab.entity.AnonymousPost;
import com.lab.entity.AnonymousComment;
import com.lab.service.AnonymousPostService;
import com.lab.service.AnonymousCommentService;
import com.lab.service.AnonymousFavoriteService;
import com.lab.service.TokenService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 匿名树洞控制器
 *
 * @author lab
 */
@Api(tags = "匿名树洞", description = "匿名树洞管理")
@RestController
@RequestMapping("/treehole")
@RequiredArgsConstructor
@CrossOrigin
public class AnonymousPostController {

    private final AnonymousPostService anonymousPostService;
    private final AnonymousCommentService anonymousCommentService;
    private final AnonymousFavoriteService anonymousFavoriteService;
    private final TokenService tokenService;

    /**
     * 获取分类统计
     */
    @ApiOperation(value = "获取分类统计")
    @GetMapping("/categories")
    public Result<List<Map<String, Object>>> getCategories() {
        List<Map<String, Object>> categories = anonymousPostService.getCategoryStats();
        return Result.success(categories);
    }

    /**
     * 获取帖子列表
     */
    @ApiOperation(value = "获取帖子列表")
    @GetMapping("/posts")
    public Result<PageResult<AnonymousPost>> getPosts(
            @ApiParam(value = "关键词") @RequestParam(required = false) String keyword,
            @ApiParam(value = "类型") @RequestParam(required = false) String type,
            @ApiParam(value = "排序：time-按时间, hot-按热度") @RequestParam(defaultValue = "time") String sortBy,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<AnonymousPost> page = anonymousPostService.getVisiblePosts(keyword, type, sortBy, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取帖子详情
     */
    @ApiOperation(value = "获取帖子详情")
    @GetMapping("/posts/{id}")
    public Result<AnonymousPost> getPost(@PathVariable Long id) {
        AnonymousPost post = anonymousPostService.getById(id);
        return post != null ? Result.success(post) : Result.notFound("帖子不存在");
    }

    /**
     * 发布帖子
     */
    @ApiOperation(value = "发布帖子")
    @PostMapping("/posts")
    public Result<String> publishPost(@RequestBody AnonymousPost post) {
        post.setStatus("visible");
        post.setUpvoteCount(0);
        post.setDownvoteCount(0);
        post.setCommentCount(0);
        post.setReportCount(0);

        boolean success = anonymousPostService.save(post);
        return success ? Result.success("发布成功") : Result.error("发布失败");
    }

    /**
     * 投票（旧版本，保留兼容）
     */
    @ApiOperation(value = "投票")
    @PostMapping("/posts/{id}/vote")
    public Result<String> vote(
            @PathVariable Long id,
            @ApiParam(value = "投票类型：1-赞同 2-反对") @RequestParam Integer voteType) {

        boolean success = anonymousPostService.vote(id, voteType);
        return success ? Result.success("投票成功") : Result.error("投票失败");
    }

    /**
     * 投票（新版本，支持更改投票）
     */
    @ApiOperation(value = "投票（支持更改）")
    @PostMapping("/posts/{id}/vote2")
    public Result<Map<String, Object>> voteWithRecord(
            @PathVariable Long id,
            @ApiParam(value = "投票类型：1-赞同 2-反对") @RequestParam Integer voteType,
            @ApiParam(value = "用户指纹") @RequestParam String fingerprint) {

        Map<String, Object> result = anonymousPostService.voteWithRecord(id, voteType, fingerprint);
        return Result.success(result);
    }

    /**
     * 批量获取投票状态
     */
    @ApiOperation(value = "批量获取投票状态")
    @PostMapping("/posts/vote-status")
    public Result<Map<Long, Integer>> getVoteStatus(
            @RequestBody Map<String, List<Long>> request,
            @RequestParam String fingerprint) {

        List<Long> postIds = request.get("postIds");
        if (postIds == null || postIds.isEmpty()) {
            return Result.success(new java.util.HashMap<>());
        }

        Long[] postIdArray = postIds.toArray(new Long[0]);
        Map<Long, Integer> voteStatus = anonymousPostService.batchGetUserVoteType(postIdArray, fingerprint);
        return Result.success(voteStatus);
    }

    /**
     * 举报
     */
    @ApiOperation(value = "举报帖子")
    @PostMapping("/posts/{id}/report")
    public Result<String> report(@PathVariable Long id) {
        boolean success = anonymousPostService.report(id);
        return success ? Result.success("举报成功") : Result.error("举报失败");
    }

    // ==================== 评论相关接口 ====================

    /**
     * 获取帖子的评论列表
     */
    @ApiOperation(value = "获取帖子的评论列表")
    @GetMapping("/posts/{postId}/comments")
    public Result<List<AnonymousComment>> getComments(@PathVariable Long postId) {
        List<AnonymousComment> comments = anonymousCommentService.getCommentsByPostId(postId);
        return Result.success(comments);
    }

    /**
     * 添加评论
     */
    @ApiOperation(value = "添加评论")
    @PostMapping("/posts/{postId}/comments")
    public Result<String> addComment(
            @PathVariable Long postId,
            @RequestBody AnonymousComment comment) {

        // 更新帖子的评论数
        anonymousPostService.incrementCommentCount(postId);

        // 保存评论
        comment.setPostId(postId);
        boolean success = anonymousCommentService.save(comment);
        return success ? Result.success("评论成功") : Result.error("评论失败");
    }

    /**
     * 删除评论
     */
    @ApiOperation(value = "删除评论")
    @DeleteMapping("/comments/{commentId}")
    public Result<String> deleteComment(@PathVariable Long commentId) {
        AnonymousComment comment = anonymousCommentService.getById(commentId);
        if (comment == null) {
            return Result.error("评论不存在");
        }

        boolean success = anonymousCommentService.removeById(commentId);
        if (success) {
            // 减少帖子的评论数
            anonymousPostService.decrementCommentCount(comment.getPostId());
        }
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    // ==================== 收藏相关接口 ====================

    /**
     * 添加收藏
     */
    @ApiOperation(value = "添加收藏")
    @PostMapping("/posts/{id}/favorite")
    public Result<String> addFavorite(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        boolean success = anonymousFavoriteService.addFavorite(userId, id);
        return success ? Result.success("收藏成功") : Result.error("收藏失败");
    }

    /**
     * 取消收藏
     */
    @ApiOperation(value = "取消收藏")
    @DeleteMapping("/posts/{id}/favorite")
    public Result<String> removeFavorite(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        boolean success = anonymousFavoriteService.removeFavorite(userId, id);
        return success ? Result.success("取消收藏成功") : Result.error("取消收藏失败");
    }

    /**
     * 批量检查收藏状态
     */
    @ApiOperation(value = "批量检查收藏状态")
    @PostMapping("/favorites/check")
    public Result<Map<Long, Boolean>> checkFavorited(
            @RequestBody Map<String, List<Long>> request,
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        List<Long> postIds = request.get("postIds");
        if (postIds == null || postIds.isEmpty()) {
            return Result.success(new java.util.HashMap<>());
        }

        Map<Long, Boolean> resultMap = new java.util.HashMap<>();
        for (Long postId : postIds) {
            resultMap.put(postId, anonymousFavoriteService.isFavorited(userId, postId));
        }
        return Result.success(resultMap);
    }

    /**
     * 获取用户的收藏列表
     */
    @ApiOperation(value = "获取用户的收藏列表")
    @GetMapping("/favorites/my")
    public Result<List<AnonymousFavorite>> getMyFavorites(@RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        List<AnonymousFavorite> favorites = anonymousFavoriteService.getUserFavorites(userId);
        return Result.success(favorites);
    }
}
