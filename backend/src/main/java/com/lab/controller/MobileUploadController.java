package com.lab.controller;

import com.lab.common.Result;
import com.lab.dto.MobileUploadImage;
import com.lab.dto.MobileUploadSession;
import com.lab.service.MobileUploadService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * 移动端上传控制器
 * 处理手机扫码上传图片相关请求
 *
 * @author lab
 */
@Slf4j
@Api(tags = "移动端上传")
@RestController
@RequestMapping("/mobile-upload")
@RequiredArgsConstructor
@CrossOrigin
public class MobileUploadController {

    private final MobileUploadService mobileUploadService;

    /**
     * 创建上传会话
     * 前端调用此接口获取 sessionId 和二维码内容
     */
    @ApiOperation(value = "创建上传会话")
    @PostMapping("/session/create")
    public Result<Map<String, Object>> createSession() {
        MobileUploadSession session = mobileUploadService.createSession();

        Map<String, Object> data = new HashMap<>();
        data.put("sessionId", session.getSessionId());
        data.put("expireTime", session.getExpireTime());
        data.put("maxImages", session.getMaxImages());

        // 二维码内容：移动端上传页面URL
        // 前端需要根据此URL生成二维码
        data.put("uploadUrl", "/mobile-upload.html?sid=" + session.getSessionId());

        return Result.success("会话创建成功", data);
    }

    /**
     * 获取会话状态
     * 前端轮询此接口获取已上传的图片
     */
    @ApiOperation(value = "获取会话状态")
    @GetMapping("/session/{sessionId}")
    public Result<MobileUploadSession> getSession(@PathVariable String sessionId) {
        MobileUploadSession session = mobileUploadService.getSession(sessionId);
        if (session == null) {
            return Result.error("会话不存在或已过期");
        }
        return Result.success(session);
    }

    /**
     * 手机端：上传图片
     * 移动端页面调用此接口上传图片
     */
    @ApiOperation(value = "上传图片")
    @PostMapping("/{sessionId}/upload")
    public Result<MobileUploadImage> uploadImage(
            @PathVariable String sessionId,
            @RequestParam("file") MultipartFile file) {
        log.info("收到移动端上传请求: sessionId={}, 文件名={}, 大小={}",
                sessionId, file.getOriginalFilename(), file.getSize());
        try {
            MobileUploadImage image = mobileUploadService.uploadImage(sessionId, file);
            log.info("移动端上传成功: sessionId={}, imageId={}", sessionId, image.getImageId());
            return Result.success("上传成功", image);
        } catch (IllegalArgumentException e) {
            log.warn("移动端上传参数错误: sessionId={}, 错误={}", sessionId, e.getMessage());
            return Result.error(e.getMessage());
        } catch (Exception e) {
            log.error("移动端上传失败: sessionId={}, 文件名={}", sessionId, file.getOriginalFilename(), e);
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 手机端：删除图片
     */
    @ApiOperation(value = "删除图片")
    @DeleteMapping("/{sessionId}/image/{imageId}")
    public Result<String> deleteImage(
            @PathVariable String sessionId,
            @PathVariable String imageId) {
        boolean deleted = mobileUploadService.deleteImage(sessionId, imageId);
        if (deleted) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }

    /**
     * 手机端：完成上传
     * 用户点击"完成"按钮时调用
     */
    @ApiOperation(value = "完成上传")
    @PostMapping("/{sessionId}/complete")
    public Result<String> completeSession(@PathVariable String sessionId) {
        boolean completed = mobileUploadService.completeSession(sessionId);
        if (completed) {
            return Result.success("上传完成");
        }
        return Result.error("操作失败");
    }

    /**
     * 前端：删除会话
     * 用户关闭弹窗时调用
     */
    @ApiOperation(value = "删除会话")
    @DeleteMapping("/session/{sessionId}")
    public Result<String> deleteSession(@PathVariable String sessionId) {
        mobileUploadService.deleteSession(sessionId);
        return Result.success("会话已删除");
    }

    /**
     * 健康检查（用于监控）
     */
    @ApiOperation(value = "健康检查")
    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new HashMap<>();
        data.put("activeSessions", mobileUploadService.getActiveSessionCount());
        data.put("status", "ok");
        return Result.success(data);
    }
}
