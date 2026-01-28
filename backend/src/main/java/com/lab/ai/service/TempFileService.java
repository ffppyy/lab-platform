package com.lab.ai.service;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.PostConstruct;

/**
 * 临时文件存储服务
 * 用于存储用户上传的代码文件（会话结束后可清理）
 */
@Slf4j
@Service
public class TempFileService {

    @Value("${app.temp.upload-dir:./temp/uploads}")
    private String uploadDir;

    /**
     * 文件存储: fileId -> FileInfo
     */
    private final Map<String, FileInfo> fileStorage = new ConcurrentHashMap<>();

    /**
     * 用户文件列表: userId -> List<fileId>
     */
    private final Map<Long, Set<String>> userFiles = new ConcurrentHashMap<>();

/**     * 初始化上传目录     */    @PostConstruct    public void init() {        try {            Path path = Paths.get(uploadDir);            if (!Files.exists(path)) {                Files.createDirectories(path);            }            log.info("临时文件上传目录初始化完成: {}", uploadDir);        } catch (IOException e) {            log.error("创建上传目录失败: {}", uploadDir, e);        }    }

    /**
     * 保存文件
     */
    public Map<String, Object> saveFiles(MultipartFile[] files, Long userId) {
        List<Map<String, Object>> uploadedFiles = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                String fileId = UUID.randomUUID().toString();
                String originalName = file.getOriginalFilename();
                long size = file.getSize();

                // 保存到磁盘
                String extension = originalName != null && originalName.contains(".")
                    ? originalName.substring(originalName.lastIndexOf("."))
                    : "";
                Path filePath = Paths.get(uploadDir, fileId + extension);
                Files.write(filePath, file.getBytes());

                // 读取文件内容（用于后续处理）
                String content = new String(file.getBytes(), StandardCharsets.UTF_8);

                // 保存文件信息
                FileInfo fileInfo = new FileInfo();
                fileInfo.setFileId(fileId);
                fileInfo.setOriginalName(originalName);
                fileInfo.setSize(size);
                fileInfo.setFilePath(filePath.toString());
                fileInfo.setContent(content);
                fileInfo.setExtension(extension);
                fileInfo.setUploadedAt(System.currentTimeMillis());
                fileInfo.setUserId(userId);

                fileStorage.put(fileId, fileInfo);

                if (userId != null) {
                    userFiles.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(fileId);
                }

                Map<String, Object> fileData = new HashMap<>();
                fileData.put("fileId", fileId);
                fileData.put("name", originalName);
                fileData.put("size", size);
                fileData.put("extension", extension);

                uploadedFiles.add(fileData);

                log.info("文件上传成功: fileId={}, name={}, size={}", fileId, originalName, size);

            } catch (IOException e) {
                log.error("保存文件失败: {}", file.getOriginalFilename(), e);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("files", uploadedFiles);
        result.put("count", uploadedFiles.size());
        return result;
    }

    /**
     * 获取文件信息
     */
    public FileInfo getFileInfo(String fileId) {
        return fileStorage.get(fileId);
    }

    /**
     * 获取文件内容
     */
    public String getFileContent(String fileId) {
        FileInfo fileInfo = fileStorage.get(fileId);
        return fileInfo != null ? fileInfo.getContent() : null;
    }

    /**
     * 获取用户的文件列表
     */
    public List<FileInfo> getUserFiles(Long userId) {
        Set<String> fileIdSet = userFiles.get(userId);
        if (fileIdSet == null) {
            return List.of();
        }

        return fileIdSet.stream()
            .map(fileStorage::get)
            .filter(Objects::nonNull)
            .toList();
    }

    /**
     * 删除文件
     */
    public void deleteFile(String fileId) {
        FileInfo fileInfo = fileStorage.remove(fileId);
        if (fileInfo != null) {
            // 从用户文件列表中移除
            if (fileInfo.getUserId() != null) {
                Set<String> files = userFiles.get(fileInfo.getUserId());
                if (files != null) {
                    files.remove(fileId);
                }
            }

            // 删除磁盘文件
            try {
                Files.deleteIfExists(Paths.get(fileInfo.getFilePath()));
            } catch (IOException e) {
                log.warn("删除磁盘文件失败: {}", fileInfo.getFilePath(), e);
            }

            log.info("文件已删除: fileId={}", fileId);
        }
    }

    /**
     * 清理用户的临时文件
     */
    public void clearUserFiles(Long userId) {
        Set<String> fileIdSet = userFiles.remove(userId);
        if (fileIdSet != null) {
            for (String fileId : fileIdSet) {
                deleteFile(fileId);
            }
        }
    }

    /**
     * 清理过期文件（超过指定时间未访问）
     */
    public void cleanupExpiredFiles(long expireMillis) {
        long now = System.currentTimeMillis();
        List<String> expiredFiles = new ArrayList<>();

        for (Map.Entry<String, FileInfo> entry : fileStorage.entrySet()) {
            FileInfo fileInfo = entry.getValue();
            if (now - fileInfo.getUploadedAt() > expireMillis) {
                expiredFiles.add(entry.getKey());
            }
        }

        for (String fileId : expiredFiles) {
            deleteFile(fileId);
        }

        if (!expiredFiles.isEmpty()) {
            log.info("清理过期文件: {} 个", expiredFiles.size());
        }
    }

    /**
     * 文件信息
     */
    @Data
    public static class FileInfo {
        private String fileId;
        private String originalName;
        private Long size;
        private String filePath;
        private String content;
        private String extension;
        private Long uploadedAt;
        private Long userId;
    }
}
