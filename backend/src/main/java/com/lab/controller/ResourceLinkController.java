package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.ResourceLink;
import com.lab.entity.ResourceLinkCategory;
import com.lab.service.ResourceLinkService;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 资源链接控制器
 */
@RestController
@RequestMapping("/resource-link")
@Api(tags = "资源链接管理")
@RequiredArgsConstructor
public class ResourceLinkController {

    private final ResourceLinkService resourceLinkService;
    private final TokenService tokenService;

    /**
     * 获取所有分类
     */
    @GetMapping("/categories")
    @ApiOperation("获取所有分类")
    public Result<List<ResourceLinkCategory>> getCategories() {
        List<ResourceLinkCategory> categories = resourceLinkService.getAllCategories();
        return Result.success(categories);
    }

    /**
     * 获取所有已通过的链接
     */
    @GetMapping("/list")
    @ApiOperation("获取所有链接")
    public Result<Map<String, Object>> getAllLinks() {
        List<ResourceLink> links = resourceLinkService.getAllApprovedLinks();
        List<ResourceLinkCategory> categories = resourceLinkService.getAllCategories();

        Map<String, Object> result = new HashMap<>();
        result.put("links", links);
        result.put("categories", categories);
        return Result.success(result);
    }

    /**
     * 按分类获取链接
     */
    @GetMapping("/category/{categoryId}")
    @ApiOperation("按分类获取链接")
    public Result<List<ResourceLink>> getLinksByCategory(@PathVariable Long categoryId) {
        List<ResourceLink> links = resourceLinkService.getLinksByCategoryId(categoryId);
        return Result.success(links);
    }

    /**
     * 搜索链接
     */
    @GetMapping("/search")
    @ApiOperation("搜索链接")
    public Result<List<ResourceLink>> searchLinks(@RequestParam String keyword) {
        List<ResourceLink> links = resourceLinkService.searchLinks(keyword);
        return Result.success(links);
    }

    /**
     * 提交新链接
     */
    @PostMapping("/submit")
    @ApiOperation("提交新链接")
    public Result<ResourceLink> submitLink(
            @RequestHeader("Authorization") String authorization,
            @RequestBody ResourceLink link) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        if (userId == null) {
            return Result.error("请先登录");
        }
        ResourceLink saved = resourceLinkService.submitLink(link, userId);
        return Result.success("提交成功，等待审核", saved);
    }

    /**
     * 获取我提交的链接
     */
    @GetMapping("/my")
    @ApiOperation("获取我提交的链接")
    public Result<List<ResourceLink>> getMyLinks(
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        if (userId == null) {
            return Result.error("请先登录");
        }
        List<ResourceLink> links = resourceLinkService.getUserLinks(userId);
        return Result.success(links);
    }

    /**
     * 删除我的链接
     */
    @DeleteMapping("/{id}")
    @ApiOperation("删除链接")
    public Result<?> deleteLink(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        if (userId == null) {
            return Result.error("请先登录");
        }
        boolean success = resourceLinkService.deleteLink(id, userId, false);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 更新链接
     */
    @PutMapping("/{id}")
    @ApiOperation("更新链接")
    public Result<?> updateLink(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @RequestBody ResourceLink link) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        if (userId == null) {
            return Result.error("请先登录");
        }
        link.setId(id);
        boolean success = resourceLinkService.updateLink(link, userId);
        return success ? Result.success("更新成功，等待重新审核") : Result.error("更新失败");
    }

    /**
     * 记录点击
     */
    @PostMapping("/{id}/click")
    @ApiOperation("记录点击")
    public Result<?> recordClick(@PathVariable Long id) {
        resourceLinkService.incrementClickCount(id);
        return Result.success();
    }

    // ========== 管理员接口 ==========

    /**
     * 获取待审核的链接
     */
    @GetMapping("/admin/pending")
    @ApiOperation("获取待审核的链接")
    public Result<List<ResourceLink>> getPendingLinks() {
        List<ResourceLink> links = resourceLinkService.getPendingLinks();
        return Result.success(links);
    }

    /**
     * 审核链接
     */
    @PostMapping("/admin/review/{id}")
    @ApiOperation("审核链接")
    public Result<?> reviewLink(@PathVariable Long id, @RequestParam Integer status) {
        boolean success = resourceLinkService.reviewLink(id, status);
        return success ? Result.success("审核完成") : Result.error("审核失败");
    }
}
