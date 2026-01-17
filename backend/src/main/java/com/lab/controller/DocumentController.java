package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Document;
import com.lab.entity.DocumentVersion;
import com.lab.entity.DocComment;
import com.lab.service.DocumentService;
import com.lab.service.DocumentVersionService;
import com.lab.service.DocCommentService;
import com.lab.service.DocFavoriteService;
import com.lab.service.NotificationService;
import com.lab.service.TokenService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 文档控制器
 *
 * @author lab
 */
@Api(tags = "文档", description = "知识库文档管理")
@RestController
@RequestMapping("/doc")
@RequiredArgsConstructor
@CrossOrigin
public class DocumentController {

    private final DocumentService documentService;
    private final DocumentVersionService documentVersionService;
    private final DocCommentService docCommentService;
    private final DocFavoriteService docFavoriteService;
    private final TokenService tokenService;
    private final NotificationService notificationService;

    /**
     * 分页查询文档
     */
    @ApiOperation(value = "分页查询文档")
    @GetMapping("/documents")
    public Result<PageResult<Document>> getDocuments(
            @ApiParam(value = "分类ID") @RequestParam(required = false) Long categoryId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "10") Integer pageSize) {

        IPage<Document> page = documentService.getDocumentPage(categoryId, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 搜索文档
     */
    @ApiOperation(value = "搜索文档")
    @GetMapping("/search")
    public Result<PageResult<Document>> searchDocuments(
            @ApiParam(value = "关键词") @RequestParam String keyword,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "10") Integer pageSize) {

        IPage<Document> page = documentService.searchDocuments(keyword, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取文档详情
     */
    @ApiOperation(value = "获取文档详情")
    @GetMapping("/documents/{id}")
    public Result<Document> getDocument(@PathVariable Long id) {
        // 增加浏览次数
        documentService.incrementViewCount(id);

        Document doc = documentService.getById(id);
        return doc != null ? Result.success(doc) : Result.notFound("文档不存在");
    }

    /**
     * 创建文档
     */
    @ApiOperation(value = "创建文档")
    @PostMapping("/documents")
    public Result<String> createDocument(
            @RequestHeader("Authorization") String authorization,
            @RequestBody Document document) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 设置作者ID
        document.setAuthorId(userId);

        boolean success = documentService.save(document);
        return success ? Result.success("创建成功") : Result.error("创建失败");
    }

    /**
     * 更新文档（带版本控制）
     */
    @ApiOperation(value = "更新文档")
    @PutMapping("/documents/{id}")
    public Result<String> updateDocument(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @RequestBody Document document) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        document.setId(id);

        // 使用带版本控制的更新方法
        boolean success = documentService.updateDocumentWithVersion(document, userId, "文档更新");
        return success ? Result.success("更新成功") : Result.error("更新失败");
    }

    /**
     * 删除文档
     */
    @ApiOperation(value = "删除文档")
    @DeleteMapping("/documents/{id}")
    public Result<String> deleteDocument(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorization) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 获取文档信息
        Document document = documentService.getById(id);
        if (document == null) {
            return Result.error("文档不存在");
        }

        // 判断是否是文档作者
        if (!document.getAuthorId().equals(userId)) {
            return Result.error("无权删除此文档");
        }

        boolean success = documentService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 获取文档版本列表
     */
    @ApiOperation(value = "获取文档版本列表")
    @GetMapping("/documents/{id}/versions")
    public Result<List<DocumentVersion>> getDocumentVersions(@PathVariable Long id) {
        List<DocumentVersion> versions = documentVersionService.getDocumentVersions(id);
        return Result.success(versions);
    }

    /**
     * 获取文档指定版本
     */
    @ApiOperation(value = "获取文档指定版本")
    @GetMapping("/documents/{id}/versions/{versionNumber}")
    public Result<DocumentVersion> getDocumentVersion(
            @PathVariable Long id,
            @PathVariable Integer versionNumber) {
        DocumentVersion version = documentVersionService.getVersion(id, versionNumber);
        return version != null ? Result.success(version) : Result.notFound("版本不存在");
    }

    /**
     * 获取用户创建的文档列表
     */
    @ApiOperation(value = "获取用户创建的文档列表")
    @GetMapping("/documents/user/{userId}")
    public Result<PageResult<Document>> getUserDocuments(
            @PathVariable Long userId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "10") Integer pageSize) {

        IPage<Document> page = documentService.getUserDocuments(userId, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    // ==================== 评论相关接口 ====================

    /**
     * 获取用户对文档的评论列表
     */
    @ApiOperation(value = "获取用户对文档的评论列表")
    @GetMapping("/comments/user/{userId}")
    public Result<PageResult<DocComment>> getUserDocComments(
            @PathVariable Long userId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        var page = docCommentService.getUserComments(userId, pageNum, pageSize);
        PageResult<DocComment> pageResult = PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        );
        return Result.success(pageResult);
    }

    // ==================== 收藏相关接口 ====================

    /**
     * 添加文档收藏
     */
    @ApiOperation(value = "添加文档收藏")
    @PostMapping("/documents/{documentId}/favorite")
    public Result<String> addFavorite(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long documentId) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean success = docFavoriteService.addFavorite(userId, documentId);
        if (success) {
            // 如果文档作者不是收藏者，创建通知
            Document document = documentService.getById(documentId);
            if (document != null && document.getAuthorId() != null && !document.getAuthorId().equals(userId)) {
                String sourceContent = document.getTitle();
                if (sourceContent != null && sourceContent.length() > 50) {
                    sourceContent = sourceContent.substring(0, 50) + "...";
                }

                // 创建收藏通知（使用回复类型，但内容是"收藏了你的文档"）
                notificationService.createLikeNotification(
                    document.getAuthorId(),
                    userId,
                    "document",
                    documentId,
                    sourceContent
                );
            }
            return Result.success("收藏成功");
        }
        return Result.error("收藏失败");
    }

    /**
     * 取消文档收藏
     */
    @ApiOperation(value = "取消文档收藏")
    @DeleteMapping("/documents/{documentId}/favorite")
    public Result<String> removeFavorite(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long documentId) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean success = docFavoriteService.removeFavorite(userId, documentId);
        return success ? Result.success("取消收藏成功") : Result.error("取消收藏失败");
    }

    /**
     * 检查文档是否已收藏
     */
    @ApiOperation(value = "检查文档是否已收藏")
    @GetMapping("/documents/{documentId}/favorite")
    public Result<Boolean> checkFavorite(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long documentId) {
        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean favorited = docFavoriteService.isFavorited(userId, documentId);
        return Result.success(favorited);
    }

    /**
     * 获取用户的文档收藏列表
     */
    @ApiOperation(value = "获取用户的文档收藏列表")
    @GetMapping("/favorites/user/{userId}")
    public Result<PageResult<Document>> getUserDocFavorites(
            @PathVariable Long userId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        // 获取用户的收藏列表
        var favorites = docFavoriteService.getUserFavorites(userId);

        if (favorites.isEmpty()) {
            var emptyPage = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<Document>(pageNum, pageSize);
            emptyPage.setRecords(new java.util.ArrayList<>());
            emptyPage.setTotal(0);
            return Result.success(PageResult.of(
                    emptyPage.getCurrent(),
                    emptyPage.getSize(),
                    emptyPage.getTotal(),
                    emptyPage.getRecords()
            ));
        }

        // 提取documentId列表
        var documentIds = favorites.stream()
                .map(com.lab.entity.DocFavorite::getDocumentId)
                .collect(java.util.stream.Collectors.toList());

        // 分页查询
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, documentIds.size());

        if (fromIndex >= documentIds.size()) {
            var emptyPage = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<Document>(pageNum, pageSize);
            emptyPage.setRecords(new java.util.ArrayList<>());
            emptyPage.setTotal(0);
            return Result.success(PageResult.of(
                    emptyPage.getCurrent(),
                    emptyPage.getSize(),
                    emptyPage.getTotal(),
                    emptyPage.getRecords()
            ));
        }

        var pagedDocumentIds = documentIds.subList(fromIndex, toIndex);

        // 查询文档详情
        var documents = documentService.listByIds(pagedDocumentIds);

        // 按收藏时间倒序排序
        var favoriteMap = favorites.stream()
                .collect(java.util.stream.Collectors.toMap(com.lab.entity.DocFavorite::getDocumentId, f -> f));
        documents.sort((a, b) -> {
            var favA = favoriteMap.get(a.getId());
            var favB = favoriteMap.get(b.getId());

            // 处理可能的null值
            if (favA == null || favA.getCreatedAt() == null) return 1;
            if (favB == null || favB.getCreatedAt() == null) return -1;

            return favB.getCreatedAt().compareTo(favA.getCreatedAt());
        });

        // 构造分页结果
        var page = new com.baomidou.mybatisplus.extension.plugins.pagination.Page<Document>(pageNum, pageSize);
        page.setRecords(documents);
        page.setTotal(documentIds.size());

        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }
}
