package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Changelog;
import com.lab.entity.User;
import com.lab.service.ChangelogService;
import com.lab.service.NotificationService;
import com.lab.service.TokenService;
import com.lab.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 更新日志控制器
 *
 * @author lab
 */
@Api(tags = "更新日志", description = "系统更新日志管理")
@RestController
@RequestMapping("/changelog")
@RequiredArgsConstructor
@CrossOrigin
public class ChangelogController {

    private final ChangelogService changelogService;
    private final TokenService tokenService;
    private final NotificationService notificationService;
    private final UserService userService;

    /**
     * 获取更新日志列表（分页）
     */
    @ApiOperation(value = "获取更新日志列表（分页）")
    @GetMapping("/list")
    public Result<PageResult<Changelog>> getChangelogList(
            @ApiParam(value = "类型") @RequestParam(required = false) String type,
            @ApiParam(value = "年份") @RequestParam(required = false) Integer year,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Changelog> page = changelogService.getChangelogPage(type, year, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取所有更新日志（不分页，用于时间轴展示）
     */
    @ApiOperation(value = "获取所有更新日志")
    @GetMapping("/all")
    public Result<List<Changelog>> getAllChangelogs(
            @ApiParam(value = "类型") @RequestParam(required = false) String type,
            @ApiParam(value = "年份") @RequestParam(required = false) Integer year) {

        List<Changelog> changelogs = changelogService.getAllChangelogs(type, year);
        return Result.success(changelogs);
    }

    /**
     * 获取所有年份
     */
    @ApiOperation(value = "获取所有年份")
    @GetMapping("/years")
    public Result<List<Integer>> getAllYears() {
        return Result.success(changelogService.getAllYears());
    }

    /**
     * 获取更新日志详情
     */
    @ApiOperation(value = "获取更新日志详情")
    @GetMapping("/{id}")
    public Result<Changelog> getChangelog(@PathVariable Long id) {
        Changelog changelog = changelogService.getById(id);
        return changelog != null ? Result.success(changelog) : Result.notFound("更新日志不存在");
    }

    /**
     * 获取最新版本
     */
    @ApiOperation(value = "获取最新版本")
    @GetMapping("/latest")
    public Result<Changelog> getLatestVersion() {
        Changelog latest = changelogService.getLatestVersion();
        return latest != null ? Result.success(latest) : Result.notFound("暂无更新日志");
    }

    /**
     * 检查是否为管理员
     */
    private boolean isAdmin(String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        User user = userService.getById(userId);
        return user != null && "admin".equals(user.getRole());
    }

    /**
     * 添加更新日志（仅管理员）
     */
    @ApiOperation(value = "添加更新日志")
    @PostMapping
    public Result<Changelog> addChangelog(
            @RequestHeader("Authorization") String authorization,
            @RequestBody Changelog changelog) {

        if (!isAdmin(authorization)) {
            return Result.error("无权限操作，仅管理员可添加更新日志");
        }

        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        changelog.setCreatedBy(userId);
        if (changelog.getIsMajor() == null) {
            changelog.setIsMajor(0);
        }

        boolean success = changelogService.save(changelog);
        if (success) {
            // 给所有用户发送更新通知
            notificationService.sendChangelogNotificationToAll(
                changelog.getVersion(),
                changelog.getTitle(),
                changelog.getId()
            );
            return Result.success("添加成功", changelog);
        }
        return Result.error("添加失败");
    }

    /**
     * 更新更新日志（仅管理员）
     */
    @ApiOperation(value = "更新更新日志")
    @PutMapping("/{id}")
    public Result<Changelog> updateChangelog(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @RequestBody Changelog changelog) {

        if (!isAdmin(authorization)) {
            return Result.error("无权限操作，仅管理员可修改更新日志");
        }

        Changelog existing = changelogService.getById(id);
        if (existing == null) {
            return Result.error("更新日志不存在");
        }

        changelog.setId(id);
        boolean success = changelogService.updateById(changelog);
        return success ? Result.success("更新成功", changelog) : Result.error("更新失败");
    }

    /**
     * 删除更新日志（仅管理员）
     */
    @ApiOperation(value = "删除更新日志")
    @DeleteMapping("/{id}")
    public Result<String> deleteChangelog(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {

        if (!isAdmin(authorization)) {
            return Result.error("无权限操作，仅管理员可删除更新日志");
        }

        Changelog existing = changelogService.getById(id);
        if (existing == null) {
            return Result.error("更新日志不存在");
        }

        boolean success = changelogService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 获取统计信息
     */
    @ApiOperation(value = "获取更新日志统计")
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", changelogService.countTotal());
        stats.put("majorUpdates", changelogService.countMajorUpdates());
        stats.put("typeStats", changelogService.getTypeStats());
        stats.put("years", changelogService.getAllYears());
        stats.put("latestVersion", changelogService.getLatestVersion());
        return Result.success(stats);
    }
}
