package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Document;
import com.lab.service.DocumentService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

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
    public Result<String> createDocument(@RequestBody Document document) {
        boolean success = documentService.save(document);
        return success ? Result.success("创建成功") : Result.error("创建失败");
    }

    /**
     * 更新文档
     */
    @ApiOperation(value = "更新文档")
    @PutMapping("/documents/{id}")
    public Result<String> updateDocument(@PathVariable Long id, @RequestBody Document document) {
        document.setId(id);
        boolean success = documentService.updateById(document);
        return success ? Result.success("更新成功") : Result.error("更新失败");
    }

    /**
     * 删除文档
     */
    @ApiOperation(value = "删除文档")
    @DeleteMapping("/documents/{id}")
    public Result<String> deleteDocument(@PathVariable Long id) {
        boolean success = documentService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }
}
