package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.AnonymousPost;
import com.lab.entity.AnonymousComment;
import com.lab.service.AnonymousPostService;
import com.lab.service.AnonymousCommentService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    /**
     * 获取帖子列表
     */
    @ApiOperation(value = "获取帖子列表")
    @GetMapping("/posts")
    public Result<PageResult<AnonymousPost>> getPosts(
            @ApiParam(value = "类型") @RequestParam(required = false) String type,
            @ApiParam(value = "排序：time-按时间, hot-按热度") @RequestParam(defaultValue = "time") String sortBy,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<AnonymousPost> page = anonymousPostService.getVisiblePosts(type, sortBy, pageNum, pageSize);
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
     * 投票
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
}
