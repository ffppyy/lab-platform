package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Photo;
import com.lab.service.CosService;
import com.lab.service.PhotoService;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 照片控制器
 *
 * @author lab
 */
@Api(tags = "实验室相册", description = "照片管理")
@RestController
@RequestMapping("/photo")
@RequiredArgsConstructor
@CrossOrigin
public class PhotoController {

    private final PhotoService photoService;
    private final CosService cosService;
    private final TokenService tokenService;

    /**
     * 获取照片列表
     */
    @ApiOperation(value = "获取照片列表")
    @GetMapping("/list")
    public Result<PageResult<Photo>> getPhotoList(
            @ApiParam(value = "分类") @RequestParam(required = false) String category,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "20") Integer pageSize) {

        IPage<Photo> page = photoService.getPhotoPage(category, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取照片详情
     */
    @ApiOperation(value = "获取照片详情")
    @GetMapping("/{id}")
    public Result<Photo> getPhoto(@PathVariable Long id) {
        Photo photo = photoService.getById(id);
        if (photo != null) {
            photoService.incrementViewCount(id);
            return Result.success(photo);
        }
        return Result.notFound("照片不存在");
    }

    /**
     * 上传照片
     */
    @ApiOperation(value = "上传照片")
    @PostMapping("/upload")
    public Result<Photo> uploadPhoto(
            @RequestHeader("Authorization") String authorization,
            @RequestParam("file") MultipartFile file,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam("category") String category,
            @RequestParam(value = "photoDate", required = false) String photoDate) {

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Result.error("只能上传图片文件");
        }

        // 从token中解析用户ID
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        try {
            // 上传到COS
            String[] urls = cosService.uploadImage(file, "photos");

            // 保存照片信息
            Photo photo = new Photo();
            photo.setUserId(userId);
            photo.setTitle(title);
            photo.setDescription(description);
            photo.setUrl(urls[0]);
            photo.setThumbnailUrl(urls[1]);
            photo.setCategory(category);
            photo.setFileSize(file.getSize());
            photo.setViewCount(0);

            if (photoDate != null && !photoDate.isEmpty()) {
                photo.setPhotoDate(LocalDateTime.parse(photoDate + "T00:00:00"));
            } else {
                photo.setPhotoDate(LocalDateTime.now());
            }

            photoService.save(photo);

            return Result.success("上传成功", photo);
        } catch (Exception e) {
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 删除照片
     */
    @ApiOperation(value = "删除照片")
    @DeleteMapping("/{id}")
    public Result<String> deletePhoto(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {

        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        Photo photo = photoService.getById(id);
        if (photo == null) {
            return Result.error("照片不存在");
        }

        // 验证权限（只能删除自己上传的照片）
        if (!photo.getUserId().equals(userId)) {
            return Result.error("无权删除此照片");
        }

        // 从COS删除文件
        if (photo.getUrl() != null) {
            cosService.deleteFile(photo.getUrl());
        }

        // 删除数据库记录
        boolean success = photoService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 获取统计信息
     */
    @ApiOperation(value = "获取照片统计")
    @GetMapping("/stats")
    public Result<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("total", photoService.countTotal());
        stats.put("categoryStats", photoService.getCategoryStats());
        return Result.success(stats);
    }
}
