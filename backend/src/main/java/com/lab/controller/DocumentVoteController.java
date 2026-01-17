package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.Document;
import com.lab.entity.DocumentVote;
import com.lab.service.DocumentService;
import com.lab.service.DocumentVoteService;
import com.lab.service.NotificationService;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 文档投票控制器
 *
 * @author lab
 */
@Api(tags = "文档投票", description = "知识库文档投票功能")
@RestController
@RequestMapping("/doc")
@RequiredArgsConstructor
@CrossOrigin
public class DocumentVoteController {

    private final DocumentVoteService documentVoteService;
    private final TokenService tokenService;
    private final DocumentService documentService;
    private final NotificationService notificationService;

    /**
     * 获取用户对文档的投票
     */
    @ApiOperation(value = "获取用户对文档的投票")
    @GetMapping("/documents/{documentId}/vote")
    public Result<DocumentVote> getUserVote(
            @PathVariable Long documentId,
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        DocumentVote vote = documentVoteService.getUserVote(documentId, userId);
        return Result.success(vote);
    }

    /**
     * 投票（点赞或点踩）
     */
    @ApiOperation(value = "投票")
    @PostMapping("/documents/{documentId}/vote")
    public Result<String> vote(
            @PathVariable Long documentId,
            @RequestHeader("Authorization") String authorization,
            @ApiParam(value = "投票类型: up（点赞）, down（点踩）")
            @RequestParam String voteType) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 检查是否是第一次点赞（用于通知）
        boolean isFirstVote = documentVoteService.getUserVote(documentId, userId) == null;

        boolean success = documentVoteService.vote(documentId, userId, voteType);
        if (success && isFirstVote && "up".equals(voteType)) {
            // 如果是第一次点赞，创建通知
            Document document = documentService.getById(documentId);
            if (document != null && document.getAuthorId() != null && !document.getAuthorId().equals(userId)) {
                String sourceContent = document.getTitle();
                if (sourceContent != null && sourceContent.length() > 50) {
                    sourceContent = sourceContent.substring(0, 50) + "...";
                }
                notificationService.createLikeNotification(
                    document.getAuthorId(),
                    userId,
                    "document",
                    documentId,
                    sourceContent
                );
            }
        }

        return success ? Result.success("投票成功") : Result.error("投票失败");
    }

    /**
     * 取消投票
     */
    @ApiOperation(value = "取消投票")
    @DeleteMapping("/documents/{documentId}/vote")
    public Result<String> cancelVote(
            @PathVariable Long documentId,
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean success = documentVoteService.cancelVote(documentId, userId);
        return success ? Result.success("取消投票成功") : Result.error("取消投票失败");
    }
}
