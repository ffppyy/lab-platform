package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.SnowballStats;
import com.lab.service.SnowballStatsService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 打雪仗游戏控制器
 *
 * @author lab
 */
@Slf4j
@RestController
@RequestMapping("/api/snowball")
@Api(tags = "打雪仗游戏")
public class SnowballController {

    @Resource
    private SnowballStatsService snowballStatsService;

    @GetMapping("/stats/{userId}")
    @ApiOperation("获取用户游戏统计")
    public Result<SnowballStats> getStats(@PathVariable Long userId) {
        SnowballStats stats = snowballStatsService.getByUserId(userId);
        return Result.success(stats);
    }

    @GetMapping("/ws-url")
    @ApiOperation("获取WebSocket连接地址")
    public Result<String> getWsUrl() {
        // 返回WebSocket地址
        String wsUrl = "ws://localhost:8080/ws/snowball";
        return Result.success(wsUrl);
    }
}
