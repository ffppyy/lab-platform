package com.lab.controller;

import com.lab.common.Result;
import com.lab.service.NotificationService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 测试控制器 - 用于测试通知功能
 *
 * @author lab
 */
@Slf4j
@Api(tags = "测试-消息通知")
@RestController
@RequestMapping("/test/notification")
@RequiredArgsConstructor
@CrossOrigin
public class TestNotificationController {

    private final NotificationService notificationService;

    /**
     * 测试创建点赞通知
     */
    @ApiOperation(value = "测试创建点赞通知")
    @PostMapping("/test-like")
    public Result<String> testCreateLikeNotification(@RequestBody Map<String, Object> params) {
        try {
            Long receiverId = Long.valueOf(params.get("receiverId").toString());
            Long senderId = Long.valueOf(params.get("senderId").toString());
            String sourceType = params.get("sourceType").toString();
            Long sourceId = Long.valueOf(params.get("sourceId").toString());
            String sourceContent = params.get("sourceContent").toString();

            log.info("测试创建点赞通知: receiverId={}, senderId={}, sourceType={}",
                    receiverId, senderId, sourceType);

            notificationService.createLikeNotification(receiverId, senderId, sourceType, sourceId, sourceContent);

            return Result.success("测试通知创建成功");
        } catch (Exception e) {
            log.error("创建测试通知失败", e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    /**
     * 测试创建回复通知
     */
    @ApiOperation(value = "测试创建回复通知")
    @PostMapping("/test-reply")
    public Result<String> testCreateReplyNotification(@RequestBody Map<String, Object> params) {
        try {
            Long receiverId = Long.valueOf(params.get("receiverId").toString());
            Long senderId = Long.valueOf(params.get("senderId").toString());
            String sourceType = params.get("sourceType").toString();
            Long sourceId = Long.valueOf(params.get("sourceId").toString());
            String sourceContent = params.get("sourceContent").toString();

            log.info("测试创建回复通知: receiverId={}, senderId={}, sourceType={}",
                    receiverId, senderId, sourceType);

            notificationService.createReplyNotification(receiverId, senderId, sourceType, sourceId, sourceContent);

            return Result.success("测试通知创建成功");
        } catch (Exception e) {
            log.error("创建测试通知失败", e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    /**
     * 测试检查 - 获取所有通知
     */
    @ApiOperation(value = "测试获取所有通知")
    @GetMapping("/list-all")
    public Result<Map<String, Object>> listAllNotifications() {
        try {
            Map<String, Object> result = new HashMap<>();
            result.put("total", notificationService.count());
            result.put("notifications", notificationService.list());

            log.info("获取所有通知: 总数={}", result.get("total"));

            return Result.success(result);
        } catch (Exception e) {
            log.error("获取通知失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    /**
     * 测试检查 - 清空所有通知
     */
    @ApiOperation(value = "测试清空所有通知")
    @DeleteMapping("/clear-all")
    public Result<String> clearAllNotifications() {
        try {
            int count = (int) notificationService.count();
            notificationService.remove(null);
            log.info("清空所有通知: 清空数量={}", count);
            return Result.success("已清空 " + count + " 条通知");
        } catch (Exception e) {
            log.error("清空通知失败", e);
            return Result.error("清空失败: " + e.getMessage());
        }
    }
}
