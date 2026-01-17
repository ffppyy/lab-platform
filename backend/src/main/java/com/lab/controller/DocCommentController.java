package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.DocComment;
import com.lab.entity.Document;
import com.lab.service.DocCommentService;
import com.lab.service.DocumentService;
import com.lab.service.NotificationService;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文档评论控制器
 *
 * @author lab
 */
@Api(tags = "文档评论", description = "知识库文档评论管理")
@RestController
@RequestMapping("/doc")
@RequiredArgsConstructor
@CrossOrigin
public class DocCommentController {

    private final DocCommentService docCommentService;
    private final DocumentService documentService;
    private final TokenService tokenService;
    private final NotificationService notificationService;

    /**
     * 获取文档的所有评论
     */
    @ApiOperation(value = "获取文档的所有评论")
    @GetMapping("/documents/{documentId}/comments")
    public Result<List<DocComment>> getDocumentComments(@PathVariable Long documentId) {
        List<DocComment> comments = docCommentService.getDocumentComments(documentId);
        return Result.success(comments);
    }

    /**
     * 添加评论
     */
    @ApiOperation(value = "添加评论")
    @PostMapping("/documents/{documentId}/comments")
    public Result<DocComment> addComment(
            @PathVariable Long documentId,
            @RequestHeader("Authorization") String authorization,
            @ApiParam(value = "评论内容") @RequestParam String content,
            @ApiParam(value = "父评论ID（可选）") @RequestParam(required = false) Long parentId) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 验证文档是否存在
        Document document = documentService.getById(documentId);
        if (document == null) {
            return Result.notFound("文档不存在");
        }

        boolean success = docCommentService.addComment(documentId, userId, content, parentId);
        if (success) {
            // 如果文档作者不是评论者，创建通知
            if (document.getAuthorId() != null && !document.getAuthorId().equals(userId)) {
                String sourceContent = document.getTitle();
                if (sourceContent != null && sourceContent.length() > 50) {
                    sourceContent = sourceContent.substring(0, 50) + "...";
                }
                notificationService.createReplyNotification(
                    document.getAuthorId(),
                    userId,
                    "document",
                    documentId,
                    sourceContent
                );
            }

            // 返回新添加的评论（包含用户信息）
            List<DocComment> comments = docCommentService.getDocumentComments(documentId);
            return Result.success(comments.get(comments.size() - 1));
        }
        return Result.error("评论失败");
    }

    /**
     * 删除评论
     */
    @ApiOperation(value = "删除评论")
    @DeleteMapping("/documents/{documentId}/comments/{commentId}")
    public Result<String> deleteComment(
            @PathVariable Long documentId,
            @PathVariable Long commentId,
            @RequestHeader("Authorization") String authorization) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 验证评论是否属于当前用户
        DocComment comment = docCommentService.getById(commentId);
        if (comment == null) {
            return Result.notFound("评论不存在");
        }

        if (!comment.getUserId().equals(userId)) {
            return Result.error("无权删除此评论");
        }

        boolean success = docCommentService.deleteComment(commentId);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }
}
