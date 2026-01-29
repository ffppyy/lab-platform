package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.Notification;
import com.lab.service.NotificationService;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 消息通知控制器
 *
 * @author lab
 */
@Api(tags = "消息通知", description = "用户消息通知功能")
@RestController
@RequestMapping("/notification")
@RequiredArgsConstructor
@CrossOrigin
public class NotificationController {

    private final NotificationService notificationService;
    private final TokenService tokenService;

    /**
     * 获取用户的通知列表
     */
    @ApiOperation(value = "获取通知列表")
    @GetMapping("/list")
    public Result<List<Notification>> getNotifications(@RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        List<Notification> notifications = notificationService.getUserNotifications(userId);
        return Result.success(notifications);
    }

    /**
     * 获取未读通知数量
     */
    @ApiOperation(value = "获取未读通知数量")
    @GetMapping("/unread-count")
    public Result<Integer> getUnreadCount(@RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);
        //todo
//        int count = notificationService.getUnreadCount(userId);
        int count = 0;
        return Result.success(count);
    }

    /**
     * 标记通知为已读
     */
    @ApiOperation(value = "标记通知为已读")
    @PutMapping("/{id}/read")
    public Result<String> markAsRead(
            @PathVariable Long id,
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean success = notificationService.markAsRead(id, userId);
        return success ? Result.success("标记成功") : Result.error("标记失败");
    }

    /**
     * 标记所有通知为已读
     */
    @ApiOperation(value = "标记所有通知为已读")
    @PutMapping("/read-all")
    public Result<String> markAllAsRead(@RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        notificationService.markAllAsRead(userId);
        return Result.success("标记成功");
    }
}
