package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Document;
import com.lab.entity.DocumentVersion;
import com.lab.entity.DocComment;
import com.lab.service.DocumentService;
import com.lab.service.DocumentVersionService;
import com.lab.service.DocumentCategoryService;
import com.lab.service.DocumentReadService;
import com.lab.service.DocCommentService;
import com.lab.service.DocFavoriteService;
import com.lab.service.NotificationService;
import com.lab.service.TokenService;
import com.lab.entity.DocumentCategory;
import com.lab.entity.DocumentRead;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.ArrayList;
import java.util.stream.Collectors;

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
    private final DocumentCategoryService documentCategoryService;
    private final DocumentReadService documentReadService;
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

    // ==================== 分类相关接口 ====================

    /**
     * 获取文档分类列表
     */
    @ApiOperation(value = "获取文档分类列表")
    @GetMapping("/categories")
    public Result<List<DocumentCategory>> getCategories() {
        List<DocumentCategory> categories = documentCategoryService.getCategoriesWithCount();
        return Result.success(categories);
    }

    /**
     * 创建文档分类
     */
    @ApiOperation(value = "创建文档分类")
    @PostMapping("/categories")
    public Result<DocumentCategory> createCategory(
            @RequestHeader("Authorization") String authorization,
            @RequestBody DocumentCategory category) {
        // 验证用户已登录
        String token = authorization.replace("Bearer ", "");
        tokenService.getUserIdFromToken(token);

        // 设置默认值
        if (category.getSortOrder() == null) {
            category.setSortOrder(0);
        }

        boolean success = documentCategoryService.save(category);
        if (success) {
            return Result.success(category);
        }
        return Result.error("创建分类失败");
    }

    /**
     * 按分类分组获取文档（首页展示用）
     * 每个分类返回最新的几篇文档，并标记已读状态
     */
    @ApiOperation(value = "按分类分组获取文档")
    @GetMapping("/documents/grouped")
    public Result<List<Map<String, Object>>> getDocumentsGroupedByCategory(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @ApiParam(value = "每个分类显示的文档数量") @RequestParam(defaultValue = "6") Integer limit) {

        // 获取当前用户ID（如果已登录）
        Long userId = null;
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.replace("Bearer ", "");
            try {
                userId = tokenService.getUserIdFromToken(token);
            } catch (Exception e) {
                // 未登录或token无效，继续执行
            }
        }

        // 获取所有分类
        List<DocumentCategory> categories = documentCategoryService.getCategoriesWithCount();

        List<Map<String, Object>> result = new ArrayList<>();

        for (DocumentCategory category : categories) {
            // 跳过没有文档的分类
            if (category.getDocumentCount() == null || category.getDocumentCount() == 0) {
                continue;
            }

            // 获取该分类下的文档（按排序和时间倒序）
            List<Document> documents = documentService.lambdaQuery()
                    .eq(Document::getCategoryId, category.getId())
                    .eq(Document::getIsPublic, 1)
                    .orderByDesc(Document::getIsTop)
                    .orderByDesc(Document::getSortOrder)
                    .orderByDesc(Document::getCreatedAt)
                    .last("LIMIT " + limit)
                    .list();

            if (documents.isEmpty()) {
                continue;
            }

            // 填充作者信息
            documentService.enrichAuthorInfoPublic(documents);

            // 获取已读状态
            Set<Long> readDocIds = new java.util.HashSet<>();
            if (userId != null) {
                List<Long> docIds = documents.stream().map(Document::getId).collect(Collectors.toList());
                readDocIds = documentReadService.getReadDocumentIds(userId, docIds);
            }

            // 构建分类数据
            Map<String, Object> categoryData = new HashMap<>();
            categoryData.put("id", category.getId());
            categoryData.put("name", category.getName());
            categoryData.put("documentCount", category.getDocumentCount());

            // 构建文档列表（带已读状态和封面图）
            List<Map<String, Object>> documentList = new ArrayList<>();
            for (Document doc : documents) {
                Map<String, Object> docData = new HashMap<>();
                docData.put("id", doc.getId());
                docData.put("title", doc.getTitle());
                docData.put("authorName", doc.getAuthorRealName() != null ? doc.getAuthorRealName() : doc.getAuthorNickname());
                docData.put("authorAvatar", doc.getAuthorAvatar());
                docData.put("viewCount", doc.getViewCount());
                docData.put("likeCount", doc.getLikeCount());
                docData.put("commentCount", doc.getCommentCount());
                docData.put("isTop", doc.getIsTop());
                docData.put("createdAt", doc.getCreatedAt());
                docData.put("updatedAt", doc.getUpdatedAt());
                docData.put("isRead", readDocIds.contains(doc.getId()));
                // 从文档内容提取第一张图片作为封面
                docData.put("coverImage", extractFirstImage(doc.getContent()));
                documentList.add(docData);
            }

            categoryData.put("documents", documentList);
            result.add(categoryData);
        }

        return Result.success(result);
    }

    // ==================== 阅读记录相关接口 ====================

    /**
     * 标记文档为已读
     */
    @ApiOperation(value = "标记文档为已读")
    @PostMapping("/documents/{id}/read")
    public Result<String> markAsRead(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        documentReadService.markAsRead(userId, id);
        return Result.success("标记成功");
    }

    /**
     * 检查文档是否已读
     */
    @ApiOperation(value = "检查文档是否已读")
    @GetMapping("/documents/{id}/read")
    public Result<Boolean> checkRead(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean isRead = documentReadService.isRead(userId, id);
        return Result.success(isRead);
    }

    /**
     * 获取用户的阅读统计
     */
    @ApiOperation(value = "获取用户的阅读统计")
    @GetMapping("/read/stats")
    public Result<Map<String, Object>> getReadStats(
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        long readCount = documentReadService.getReadCount(userId);
        long totalCount = documentService.lambdaQuery()
                .eq(Document::getIsPublic, 1)
                .count();

        Map<String, Object> stats = new HashMap<>();
        stats.put("readCount", readCount);
        stats.put("totalCount", totalCount);
        stats.put("readRate", totalCount > 0 ? (double) readCount / totalCount * 100 : 0);

        return Result.success(stats);
    }

    /**
     * 获取文档详情
     */
    @ApiOperation(value = "获取文档详情")
    @GetMapping("/documents/{id}")
    public Result<Document> getDocument(
            @PathVariable Long id,
            @RequestHeader(value = "Authorization", required = false) String authorization) {
        // 增加浏览次数
        documentService.incrementViewCount(id);

        // 如果用户已登录，标记为已读
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.replace("Bearer ", "");
            try {
                Long userId = tokenService.getUserIdFromToken(token);
                documentReadService.markAsRead(userId, id);
            } catch (Exception e) {
                // 未登录或token无效，忽略
            }
        }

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
     * 生成文档AI摘要
     */
    @ApiOperation(value = "生成文档AI摘要")
    @PostMapping("/documents/{id}/summary")
    public Result<String> generateSummary(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        // 验证用户已登录
        String token = authorization.replace("Bearer ", "");
        tokenService.getUserIdFromToken(token);

        // 检查文档是否存在
        Document document = documentService.getById(id);
        if (document == null) {
            return Result.notFound("文档不存在");
        }

        // 如果已有摘要，直接返回
        if (document.getSummary() != null && !document.getSummary().trim().isEmpty()) {
            return Result.success(document.getSummary());
        }

        // 生成摘要
        String summary = documentService.generateSummary(id);
        if (summary != null) {
            return Result.success(summary);
        }

        return Result.error("生成摘要失败，请稍后重试");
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

    /**
     * 从Markdown内容中提取第一张图片的URL
     * 支持 Markdown 图片语法 ![alt](url) 和 HTML img 标签
     */
    private String extractFirstImage(String content) {
        if (content == null || content.trim().isEmpty()) {
            return null;
        }

        // 匹配 Markdown 图片语法: ![alt](url)
        java.util.regex.Pattern mdPattern = java.util.regex.Pattern.compile("!\\[.*?\\]\\((.*?)\\)");
        java.util.regex.Matcher mdMatcher = mdPattern.matcher(content);
        if (mdMatcher.find()) {
            return mdMatcher.group(1);
        }

        // 匹配 HTML img 标签: <img src="url" 或 <img src='url'
        java.util.regex.Pattern htmlPattern = java.util.regex.Pattern.compile("<img[^>]+src=[\"']([^\"']+)[\"']", java.util.regex.Pattern.CASE_INSENSITIVE);
        java.util.regex.Matcher htmlMatcher = htmlPattern.matcher(content);
        if (htmlMatcher.find()) {
            return htmlMatcher.group(1);
        }

        return null;
    }
}
