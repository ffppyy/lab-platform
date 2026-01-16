package com.lab.controller;

import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * 图片访问控制器
 *
 * @author lab
 */
@Api(tags = "图片访问")
@RestController
@RequestMapping("/images")
@CrossOrigin
public class ImageController {

    /**
     * 获取团队图片
     */
    @ApiOperation(value = "获取团队图片")
    @GetMapping("/teams/{filename}")
    public ResponseEntity<Resource> getTeamImage(@PathVariable String filename) {
        try {
            // 从 static/images/teams/ 目录读取图片
            org.springframework.core.io.Resource resource = new ClassPathResource(
                "static/images/teams/" + filename
            );

            if (!resource.exists()) {
                return ResponseEntity.notFound().build();
            }

            // 根据文件扩展名确定Content-Type
            String contentType = determineContentType(filename);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                    .body(resource);

        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据文件扩展名确定Content-Type
     */
    private String determineContentType(String filename) {
        String extension = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
        switch (extension) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "gif":
                return "image/gif";
            case "svg":
                return "image/svg+xml";
            case "webp":
                return "image/webp";
            default:
                return "image/jpeg";
        }
    }
}
