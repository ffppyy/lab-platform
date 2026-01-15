package com.lab.controller;

import com.lab.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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

    @Value("${file.upload-path:./uploads/}")
    private String uploadPath;

    @Value("${file.access-url:http://localhost:8080/api/file/}")
    private String accessUrl;

    /**
     * 上传图片
     */
    @ApiOperation(value = "上传图片")
    @PostMapping("/upload/image")
    public Result<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        // 验证文件
        if (file.isEmpty()) {
            return Result.error("请选择文件");
        }

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || (!contentType.startsWith("image/"))) {
            return Result.error("只支持图片文件");
        }

        // 验证文件大小（10MB）
        if (file.getSize() > 10 * 1024 * 1024) {
            return Result.error("文件大小不能超过10MB");
        }

        try {
            // 创建上传目录
            String datePath = new SimpleDateFormat("yyyy/MM/dd").format(new Date());
            String relativePath = "images/" + datePath + "/";
            String fullPath = uploadPath + relativePath;

            File dir = new File(fullPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 生成文件名
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String filename = UUID.randomUUID().toString() + extension;

            // 保存文件
            Path filePath = Paths.get(fullPath + filename);
            Files.copy(file.getInputStream(), filePath);

            // 返回访问URL
            String fileUrl = accessUrl + relativePath + filename;

            Map<String, String> data = new HashMap<>();
            data.put("url", fileUrl);
            data.put("filename", filename);

            log.info("文件上传成功: {}", fileUrl);

            return Result.success("上传成功", data);
        } catch (IOException e) {
            log.error("文件上传失败", e);
            return Result.error("文件上传失败: " + e.getMessage());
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
            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String filename = UUID.randomUUID().toString() + extension;

            // 保存文件
            Path filePath = Paths.get(fullPath + filename);
            Files.copy(file.getInputStream(), filePath);

            // 返回访问URL
            String fileUrl = accessUrl + relativePath + filename;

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
