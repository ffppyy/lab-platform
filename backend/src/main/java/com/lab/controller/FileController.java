package com.lab.controller;

import com.lab.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传控制器
 *
 * @author lab
 */
@Slf4j
@Api(tags = "文件上传")
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
@CrossOrigin
public class FileController {

    private final com.lab.service.CosService cosService;

    @Value("${file.upload-path:./uploads/}")
    private String uploadPath;

    @PostConstruct
    public void init() {
        // 检查并创建上传目录
        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) {
            boolean created = uploadDir.mkdirs();
            if (created) {
                log.info("上传目录创建成功: {}", uploadPath);
            } else {
                log.error("上传目录创建失败: {}", uploadPath);
            }
        } else {
            log.info("上传目录已存在: {}", uploadPath);
        }

        // 检查目录是否可写
        if (uploadDir.exists() && !uploadDir.canWrite()) {
            log.error("上传目录不可写: {}", uploadPath);
        } else if (uploadDir.exists()) {
            log.info("上传目录可写: {}", uploadPath);
        }
    }

    /**
     * 上传图片
     */
    @ApiOperation(value = "上传图片")
    @PostMapping("/upload/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        log.info("开始上传图片: 原始文件名={}, 大小={}, ContentType={}",
                file.getOriginalFilename(), file.getSize(), file.getContentType());

        // 验证文件
        if (file.isEmpty()) {
            log.warn("上传文件为空");
            return Result.error("请选择文件");
        }

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || (!contentType.startsWith("image/"))) {
            log.warn("文件类型不正确: {}", contentType);
            return Result.error("只支持图片文件");
        }

        // 验证文件大小（15MB）
        if (file.getSize() > 15 * 1024 * 1024) {
            log.warn("文件大小超过限制: {} bytes", file.getSize());
            return Result.error("文件大小不能超过15MB");
        }

        try {
            // 创建上传目录
            String datePath = new SimpleDateFormat("yyyy/MM/dd").format(new Date());
            String relativePath = "images/" + datePath + "/";
            String fullPath = uploadPath + relativePath;

            File dir = new File(fullPath);
            if (!dir.exists()) {
                boolean created = dir.mkdirs();
                log.info("创建上传目录: {}, 结果={}", fullPath, created ? "成功" : "失败");
            }

            // 生成文件名
            String originalFilename = file.getOriginalFilename();
            String extension = getFileExtension(originalFilename);
            String filename = UUID.randomUUID().toString() + extension;

            log.info("准备保存文件: fullPath={}, filename={}", fullPath, filename);

            // 保存文件
            Path filePath = Paths.get(fullPath + filename);
            Files.copy(file.getInputStream(), filePath);

            // 返回相对路径（/api/file 是 context-path + 资源映射路径）
            String fileUrl = "/api/file/" + relativePath + filename;

            Map<String, String> data = new HashMap<>();
            data.put("url", fileUrl);
            data.put("filename", filename);

            log.info("文件上传成功: {}", fileUrl);

            return Result.success("上传成功", data);
        } catch (IOException e) {
            log.error("文件上传失败: 原始文件名={}, 大小={}, 错误信息={}",
                    file.getOriginalFilename(), file.getSize(), e.getMessage(), e);
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return ".jpg"; // 默认扩展名
        }
        int lastDotIndex = filename.lastIndexOf(".");
        if (lastDotIndex > 0 && lastDotIndex < filename.length() - 1) {
            return filename.substring(lastDotIndex);
        }
        return ".jpg"; // 默认扩展名
    }

    /**
     * 上传游戏封面到COS
     */
    @ApiOperation(value = "上传游戏封面")
    @PostMapping("/upload/game-cover")
    public Result<Map<String, String>> uploadGameCover(@RequestParam("file") MultipartFile file) {
        log.info("开始上传游戏封面: 原始文件名={}, 大小={}", file.getOriginalFilename(), file.getSize());

        // 验证文件
        if (file.isEmpty()) {
            return Result.error("请选择文件");
        }

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Result.error("只支持图片文件");
        }

        // 验证文件大小（10MB）
        if (file.getSize() > 10 * 1024 * 1024) {
            return Result.error("文件大小不能超过10MB");
        }

        try {
            // 上传到COS
            String[] urls = cosService.uploadImage(file, "game-covers");
            String fileUrl = urls[0];

            Map<String, String> data = new HashMap<>();
            data.put("url", fileUrl);
            data.put("thumbnail", urls[1]);

            log.info("游戏封面上传成功: {}", fileUrl);
            return Result.success("上传成功", data);
        } catch (Exception e) {
            log.error("游戏封面上传失败", e);
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 上传头像
     */
    @ApiOperation(value = "上传头像")
    @PostMapping("/upload/avatar")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        // 验证文件
        if (file.isEmpty()) {
            return Result.error("请选择文件");
        }

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || (!contentType.startsWith("image/"))) {
            return Result.error("只支持图片文件");
        }

        // 验证文件大小（5MB）
        if (file.getSize() > 5 * 1024 * 1024) {
            return Result.error("头像大小不能超过5MB");
        }

        try {
            // 创建头像上传目录
            String relativePath = "images/avatars/";
            String fullPath = uploadPath + relativePath;

            File dir = new File(fullPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 生成文件名
            String originalFilename = file.getOriginalFilename();
            String extension = getFileExtension(originalFilename);
            String filename = UUID.randomUUID().toString() + extension;

            // 保存文件
            Path filePath = Paths.get(fullPath + filename);
            Files.copy(file.getInputStream(), filePath);

            // 返回相对路径（/api/file 是 context-path + 资源映射路径）
            String fileUrl = "/api/file/" + relativePath + filename;

            Map<String, String> data = new HashMap<>();
            data.put("url", fileUrl);
            data.put("filename", filename);

            log.info("头像上传成功: {}", fileUrl);

            return Result.success("上传成功", data);
        } catch (IOException e) {
            log.error("头像上传失败", e);
            return Result.error("头像上传失败: " + e.getMessage());
        }
    }
}
