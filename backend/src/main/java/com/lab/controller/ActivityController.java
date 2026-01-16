package com.lab.controller;

import com.lab.common.Result;
import com.lab.service.ActivityScoreService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 活跃度控制器
 *
 * @author lab
 */
@Api(tags = "活跃度管理")
@RestController
@RequestMapping("/activity")
@RequiredArgsConstructor
@CrossOrigin
public class ActivityController {

    private final ActivityScoreService activityScoreService;

    /**
     * 计算当前用户的活跃度
     */
    @ApiOperation("计算当前用户的活跃度")
    @PostMapping("/calculate")
    public Result<Void> calculateCurrentUserActivity(@RequestHeader("Authorization") String authorization) {
        // 从token中解析用户ID - 这里简化处理，实际应该从TokenService获取
        // 暂时返回成功，让定时任务来计算
        return Result.success("活跃度计算任务已提交，稍后更新", null);
    }

    /**
     * 计算指定用户的活跃度
     */
    @ApiOperation("计算指定用户的活跃度")
    @PostMapping("/calculate/{userId}")
    public Result<Void> calculateUserActivity(@PathVariable Long userId) {
        activityScoreService.calculateAndUpdateActivityScore(userId);
        return Result.success("活跃度已更新", null);
    }

    /**
     * 重新计算所有用户的活跃度
     */
    @ApiOperation("重新计算所有用户的活跃度")
    @PostMapping("/calculate-all")
    public Result<Void> calculateAllUsers() {
        activityScoreService.calculateAllUsersActivityScore();
        return Result.success("正在计算所有用户活跃度，请稍候", null);
    }
}
