package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.TechStack;
import com.lab.service.TechStackService;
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
 * 技术栈控制器
 *
 * @author lab
 */
@Api(tags = "技术栈", description = "个人技术栈管理")
@RestController
@RequestMapping("/tech-stack")
@RequiredArgsConstructor
@CrossOrigin
public class TechStackController {

    private final TechStackService techStackService;
    private final TokenService tokenService;

    /**
     * 获取所有技术栈（公开接口，用于展示）
     */
    @ApiOperation(value = "获取所有技术栈")
    @GetMapping("/list")
    public Result<List<TechStack>> getAllTechStacks(
            @ApiParam(value = "分类") @RequestParam(required = false) String category) {
        List<TechStack> list;
        if (category != null && !category.isEmpty()) {
            // 按分类查询（暂时查所有用户的）
            list = techStackService.lambdaQuery()
                    .eq(TechStack::getIsShow, 1)
                    .eq(TechStack::getCategory, category)
                    .orderByAsc(TechStack::getSortOrder)
                    .list();
        } else {
            list = techStackService.getAllVisibleTechStacks();
        }
        return Result.success(list);
    }

    /**
     * 获取用户的技术栈
     */
    @ApiOperation(value = "获取用户技术栈")
    @GetMapping("/user/{userId}")
    public Result<List<TechStack>> getUserTechStacks(
            @PathVariable Long userId,
            @ApiParam(value = "分类") @RequestParam(required = false) String category) {
        List<TechStack> list = techStackService.getUserTechStacksByCategory(userId, category);
        return Result.success(list);
    }

    /**
     * 获取当前用户的技术栈
     */
    @ApiOperation(value = "获取我的技术栈")
    @GetMapping("/my")
    public Result<List<TechStack>> getMyTechStacks(
            @RequestHeader("Authorization") String authorization,
            @ApiParam(value = "分类") @RequestParam(required = false) String category) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        List<TechStack> list = techStackService.getUserTechStacksByCategory(userId, category);
        return Result.success(list);
    }

    /**
     * 添加技术栈
     */
    @ApiOperation(value = "添加技术栈")
    @PostMapping
    public Result<TechStack> addTechStack(
            @RequestHeader("Authorization") String authorization,
            @RequestBody TechStack techStack) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        techStack.setUserId(userId);
        if (techStack.getIsShow() == null) {
            techStack.setIsShow(1);
        }
        if (techStack.getSortOrder() == null) {
            techStack.setSortOrder(0);
        }
        if (techStack.getProficiency() == null) {
            techStack.setProficiency(50);
        }

        boolean success = techStackService.save(techStack);
        return success ? Result.success("添加成功", techStack) : Result.error("添加失败");
    }

    /**
     * 更新技术栈
     */
    @ApiOperation(value = "更新技术栈")
    @PutMapping("/{id}")
    public Result<TechStack> updateTechStack(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @RequestBody TechStack techStack) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        TechStack existing = techStackService.getById(id);
        if (existing == null) {
            return Result.error("技术栈不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            return Result.error("无权修改此技术栈");
        }

        techStack.setId(id);
        techStack.setUserId(userId);
        boolean success = techStackService.updateById(techStack);
        return success ? Result.success("更新成功", techStack) : Result.error("更新失败");
    }

    /**
     * 删除技术栈
     */
    @ApiOperation(value = "删除技术栈")
    @DeleteMapping("/{id}")
    public Result<String> deleteTechStack(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        TechStack existing = techStackService.getById(id);
        if (existing == null) {
            return Result.error("技术栈不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            return Result.error("无权删除此技术栈");
        }

        boolean success = techStackService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 获取统计信息
     */
    @ApiOperation(value = "获取技术栈统计")
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", techStackService.count());
        stats.put("categoryStats", techStackService.getCategoryStats());
        return Result.success(stats);
    }
}
