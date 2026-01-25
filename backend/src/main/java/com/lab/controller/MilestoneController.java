package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Milestone;
import com.lab.service.MilestoneService;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 里程碑控制器
 *
 * @author lab
 */
@Api(tags = "大事记", description = "实验室里程碑管理")
@RestController
@RequestMapping("/milestone")
@RequiredArgsConstructor
@CrossOrigin
public class MilestoneController {

    private final MilestoneService milestoneService;
    private final TokenService tokenService;

    /**
     * 获取里程碑列表（分页）
     */
    @ApiOperation(value = "获取里程碑列表（分页）")
    @GetMapping("/list")
    public Result<PageResult<Milestone>> getMilestoneList(
            @ApiParam(value = "分类") @RequestParam(required = false) String category,
            @ApiParam(value = "年份") @RequestParam(required = false) Integer year,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Milestone> page = milestoneService.getMilestonePage(category, year, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取所有里程碑（不分页，用于时间轴展示）
     */
    @ApiOperation(value = "获取所有里程碑")
    @GetMapping("/all")
    public Result<List<Milestone>> getAllMilestones(
            @ApiParam(value = "分类") @RequestParam(required = false) String category,
            @ApiParam(value = "年份") @RequestParam(required = false) Integer year) {

        List<Milestone> milestones = milestoneService.getAllMilestones(category, year);
        return Result.success(milestones);
    }

    /**
     * 获取所有年份
     */
    @ApiOperation(value = "获取所有年份")
    @GetMapping("/years")
    public Result<List<Integer>> getAllYears() {
        return Result.success(milestoneService.getAllYears());
    }

    /**
     * 获取里程碑详情
     */
    @ApiOperation(value = "获取里程碑详情")
    @GetMapping("/{id}")
    public Result<Milestone> getMilestone(@PathVariable Long id) {
        Milestone milestone = milestoneService.getById(id);
        return milestone != null ? Result.success(milestone) : Result.notFound("里程碑不存在");
    }

    /**
     * 添加里程碑
     */
    @ApiOperation(value = "添加里程碑")
    @PostMapping
    public Result<Milestone> addMilestone(
            @RequestHeader("Authorization") String authorization,
            @RequestBody Milestone milestone) {

        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        milestone.setUserId(userId);
        if (milestone.getIsHighlight() == null) {
            milestone.setIsHighlight(0);
        }
        if (milestone.getSortOrder() == null) {
            milestone.setSortOrder(0);
        }

        boolean success = milestoneService.save(milestone);
        return success ? Result.success("添加成功", milestone) : Result.error("添加失败");
    }

    /**
     * 更新里程碑
     */
    @ApiOperation(value = "更新里程碑")
    @PutMapping("/{id}")
    public Result<Milestone> updateMilestone(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @RequestBody Milestone milestone) {

        Milestone existing = milestoneService.getById(id);
        if (existing == null) {
            return Result.error("里程碑不存在");
        }

        milestone.setId(id);
        boolean success = milestoneService.updateById(milestone);
        return success ? Result.success("更新成功", milestone) : Result.error("更新失败");
    }

    /**
     * 删除里程碑
     */
    @ApiOperation(value = "删除里程碑")
    @DeleteMapping("/{id}")
    public Result<String> deleteMilestone(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {

        Milestone existing = milestoneService.getById(id);
        if (existing == null) {
            return Result.error("里程碑不存在");
        }

        boolean success = milestoneService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 获取统计信息
     */
    @ApiOperation(value = "获取里程碑统计")
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", milestoneService.countTotal());
        stats.put("highlights", milestoneService.countHighlights());
        stats.put("categoryStats", milestoneService.getCategoryStats());
        stats.put("years", milestoneService.getAllYears());
        return Result.success(stats);
    }
}
