package com.lab.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.common.Result;
import com.lab.entity.Announcement;
import com.lab.entity.User;
import com.lab.service.AnnouncementService;
import com.lab.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 公告控制器
 *
 * @author lab
 */
@Api(tags = "系统公告")
@RestController
@RequestMapping("/announcement")
@RequiredArgsConstructor
@CrossOrigin
public class AnnouncementController {

    private final AnnouncementService announcementService;
    private final UserService userService;

    /**
     * 获取首页公告（公开接口）
     */
    @ApiOperation("获取首页公告")
    @GetMapping("/home")
    public Result<List<Announcement>> getHomeAnnouncements(
            @RequestParam(defaultValue = "5") int limit) {
        List<Announcement> announcements = announcementService.getHomeAnnouncements(limit);
        return Result.success(announcements);
    }

    /**
     * 分页获取公告列表
     */
    @ApiOperation("分页获取公告列表")
    @GetMapping("/list")
    public Result<Page<Announcement>> getAnnouncementList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String type) {
        Page<Announcement> pageResult = announcementService.getAnnouncementPage(page, size, type);
        return Result.success(pageResult);
    }

    /**
     * 获取公告详情
     */
    @ApiOperation("获取公告详情")
    @GetMapping("/{id}")
    public Result<Announcement> getAnnouncement(@PathVariable Long id) {
        Announcement announcement = announcementService.getById(id);
        if (announcement == null) {
            return Result.error("公告不存在");
        }
        return Result.success(announcement);
    }

    /**
     * 创建公告（需要管理员权限）
     */
    @ApiOperation("创建公告")
    @PostMapping
    public Result<Announcement> createAnnouncement(
            @RequestBody Announcement announcement,
            HttpServletRequest request) {
        // 获取当前用户
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null) {
            return Result.error("请先登录");
        }

        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 设置发布者信息
        announcement.setPublisherId(userId);
        announcement.setPublisherName(user.getNickname());

        // 默认值
        if (announcement.getIsTop() == null) {
            announcement.setIsTop(false);
        }
        if (announcement.getIsEnabled() == null) {
            announcement.setIsEnabled(true);
        }
        if (announcement.getType() == null) {
            announcement.setType("notice");
        }

        Announcement created = announcementService.createAnnouncement(announcement);
        return Result.success(created);
    }

    /**
     * 更新公告
     */
    @ApiOperation("更新公告")
    @PutMapping("/{id}")
    public Result<Void> updateAnnouncement(
            @PathVariable Long id,
            @RequestBody Announcement announcement) {
        announcement.setId(id);
        boolean success = announcementService.updateAnnouncement(announcement);
        return success ? Result.success() : Result.error("更新失败");
    }

    /**
     * 删除公告
     */
    @ApiOperation("删除公告")
    @DeleteMapping("/{id}")
    public Result<Void> deleteAnnouncement(@PathVariable Long id) {
        boolean success = announcementService.removeById(id);
        return success ? Result.success() : Result.error("删除失败");
    }

    /**
     * 切换公告状态
     */
    @ApiOperation("切换公告状态")
    @PutMapping("/{id}/toggle-status")
    public Result<Void> toggleStatus(@PathVariable Long id) {
        boolean success = announcementService.toggleStatus(id);
        return success ? Result.success() : Result.error("操作失败");
    }

    /**
     * 切换置顶状态
     */
    @ApiOperation("切换置顶状态")
    @PutMapping("/{id}/toggle-top")
    public Result<Void> toggleTop(@PathVariable Long id) {
        boolean success = announcementService.toggleTop(id);
        return success ? Result.success() : Result.error("操作失败");
    }
}
