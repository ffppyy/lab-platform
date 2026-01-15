package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Publication;
import com.lab.service.PublicationService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 论文/成果控制器
 *
 * @author lab
 */
@Api(tags = "论文成果", description = "论文和成果展示")
@RestController
@RequestMapping("/publication")
@RequiredArgsConstructor
@CrossOrigin
public class PublicationController {

    private final PublicationService publicationService;

    /**
     * 获取论文列表
     */
    @ApiOperation(value = "获取论文列表")
    @GetMapping("/list")
    public Result<PageResult<Publication>> getPublications(
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "10") Integer pageSize) {

        IPage<Publication> page = publicationService.getPublicationPage(pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取论文详情
     */
    @ApiOperation(value = "获取论文详情")
    @GetMapping("/{id}")
    public Result<Publication> getPublication(@PathVariable Long id) {
        Publication pub = publicationService.getById(id);
        return pub != null ? Result.success(pub) : Result.notFound("论文不存在");
    }

    /**
     * 添加论文
     */
    @ApiOperation(value = "添加论文")
    @PostMapping
    public Result<String> addPublication(@RequestBody Publication publication) {
        boolean success = publicationService.save(publication);
        return success ? Result.success("添加成功") : Result.error("添加失败");
    }

    /**
     * 更新论文
     */
    @ApiOperation(value = "更新论文")
    @PutMapping("/{id}")
    public Result<String> updatePublication(@PathVariable Long id, @RequestBody Publication publication) {
        publication.setId(id);
        boolean success = publicationService.updateById(publication);
        return success ? Result.success("更新成功") : Result.error("更新失败");
    }

    /**
     * 删除论文
     */
    @ApiOperation(value = "删除论文")
    @DeleteMapping("/{id}")
    public Result<String> deletePublication(@PathVariable Long id) {
        boolean success = publicationService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 获取用户论文
     */
    @ApiOperation(value = "获取用户论文")
    @GetMapping("/user/{userId}")
    public Result<PageResult<Publication>> getUserPublications(
            @PathVariable Long userId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "10") Integer pageSize) {

        IPage<Publication> page = publicationService.getUserPublications(userId, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }
}
