package com.lab.service;

import com.lab.dto.MobileUploadImage;
import com.lab.dto.MobileUploadSession;
import com.lab.event.MobileUploadEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 移动端上传服务
 * 管理上传会话、图片存储
 *
 * @author lab
 */
@Slf4j
@Service
public class MobileUploadService {

    @Value("${file.upload-path:./uploads/}")
    private String uploadPath;

    private final ApplicationEventPublisher eventPublisher;

    public MobileUploadService(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    /**
     * 会话存储 (sessionId -> session)
     */
    private final ConcurrentHashMap<String, MobileUploadSession> sessionMap = new ConcurrentHashMap<>();

    /**
     * 会话过期时间（分钟）
     */
    private static final int SESSION_EXPIRE_MINUTES = 30;

    /**
     * 最大图片数量
     */
    private static final int MAX_IMAGES = 9;

    /**
     * 最大文件大小（10MB）
     */
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    @PostConstruct
    public void init() {
        log.info("移动端上传服务初始化完成，会话过期时间: {} 分钟", SESSION_EXPIRE_MINUTES);

        // 检查并创建上传目录
        File uploadDir = new File(uploadPath);
        if (!uploadDir.exists()) {
            boolean created = uploadDir.mkdirs();
            if (created) {
                log.info("移动端上传目录创建成功: {}", uploadPath);
            } else {
                log.error("移动端上传目录创建失败: {}", uploadPath);
            }
        } else {
            log.info("移动端上传目录已存在: {}", uploadPath);
        }

        // 检查目录是否可写
        if (uploadDir.exists() && !uploadDir.canWrite()) {
            log.error("移动端上传目录不可写: {}", uploadPath);
        } else if (uploadDir.exists()) {
            log.info("移动端上传目录可写: {}", uploadPath);
        }
    }

    /**
     * 创建上传会话
     */
    public MobileUploadSession createSession() {
        String sessionId = generateSessionId();
        MobileUploadSession session = new MobileUploadSession(sessionId, SESSION_EXPIRE_MINUTES);
        session.setMaxImages(MAX_IMAGES);
        sessionMap.put(sessionId, session);
        log.info("创建上传会话: sessionId={}", sessionId);
        return session;
    }

    /**
     * 获取会话
     */
    public MobileUploadSession getSession(String sessionId) {
        MobileUploadSession session = sessionMap.get(sessionId);
        if (session == null) {
            return null;
        }
        if (session.isExpired()) {
            session.setStatus("expired");
            return null;
        }
        return session;
    }

    /**
     * 上传图片
     */
    public MobileUploadImage uploadImage(String sessionId, MultipartFile file) throws IOException {
        log.info("移动端上传图片: sessionId={}, 原始文件名={}, 大小={}, ContentType={}",
                sessionId, file.getOriginalFilename(), file.getSize(), file.getContentType());

        MobileUploadSession session = getSession(sessionId);
        if (session == null) {
            log.warn("会话不存在或已过期: sessionId={}", sessionId);
            throw new IllegalArgumentException("会话不存在或已过期");
        }

        if (!session.canAddImage()) {
            log.warn("超过最大图片数量限制: sessionId={}, 当前数量={}", sessionId, session.getImages().size());
            throw new IllegalArgumentException("最多只能上传" + MAX_IMAGES + "张图片");
        }

        // 验证文件
        if (file.isEmpty()) {
            log.warn("上传文件为空: sessionId={}", sessionId);
            throw new IllegalArgumentException("请选择文件");
        }

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            log.warn("文件类型不正确: sessionId={}, contentType={}", sessionId, contentType);
            throw new IllegalArgumentException("只支持图片文件");
        }

        // 验证文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            log.warn("文件大小超过限制: sessionId={}, size={}", sessionId, file.getSize());
            throw new IllegalArgumentException("文件大小不能超过10MB");
        }

        try {
            // 保存文件
            String datePath = new SimpleDateFormat("yyyy/MM/dd").format(new Date());
            String relativePath = "images/mobile/" + datePath + "/";
            String fullPath = uploadPath + relativePath;

            File dir = new File(fullPath);
            if (!dir.exists()) {
                boolean created = dir.mkdirs();
                log.info("创建移动端上传目录: {}, 结果={}", fullPath, created ? "成功" : "失败");
            }

            // 生成文件名
            String originalFilename = file.getOriginalFilename();
            String extension = getFileExtension(originalFilename);
            String imageId = UUID.randomUUID().toString();
            String filename = imageId + extension;

            log.info("准备保存文件: sessionId={}, fullPath={}, filename={}", sessionId, fullPath, filename);

            // 保存文件
            Path filePath = Paths.get(fullPath + filename);
            Files.copy(file.getInputStream(), filePath);

            // 返回文件URL
            String imageUrl = "/api/file/" + relativePath + filename;

            // 创建图片信息
            MobileUploadImage uploadImage = new MobileUploadImage();
            uploadImage.setImageId(imageId);
            uploadImage.setImageUrl(imageUrl);
            uploadImage.setFilename(filename);
            uploadImage.setFileSize(file.getSize());
            uploadImage.setUploadTime(System.currentTimeMillis());

            // 添加到会话
            session.getImages().add(uploadImage);

            log.info("图片上传成功: sessionId={}, imageId={}, size={}", sessionId, imageId, file.getSize());

            // 发布上传事件
            eventPublisher.publishEvent(new MobileUploadEvent(this, "image_uploaded", sessionId, uploadImage));

            return uploadImage;
        } catch (IOException e) {
            log.error("移动端图片上传失败: sessionId={}, 原始文件名={}, 大小={}, 错误信息={}",
                    sessionId, file.getOriginalFilename(), file.getSize(), e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 删除图片
     */
    public boolean deleteImage(String sessionId, String imageId) {
        MobileUploadSession session = getSession(sessionId);
        if (session == null) {
            return false;
        }

        boolean removed = session.getImages().removeIf(img -> img.getImageId().equals(imageId));
        if (removed) {
            log.info("图片删除成功: sessionId={}, imageId={}", sessionId, imageId);
            // 发布删除事件
            eventPublisher.publishEvent(new MobileUploadEvent(this, "image_deleted", sessionId, imageId));
        }
        return removed;
    }

    /**
     * 完成会话
     */
    public boolean completeSession(String sessionId) {
        MobileUploadSession session = getSession(sessionId);
        if (session == null) {
            return false;
        }
        session.setStatus("completed");
        log.info("会话完成: sessionId={}, images={}", sessionId, session.getImages().size());

        // 发布完成事件
        eventPublisher.publishEvent(new MobileUploadEvent(this, "session_completed", sessionId));

        return true;
    }

    /**
     * 删除会话
     */
    public void deleteSession(String sessionId) {
        MobileUploadSession session = sessionMap.remove(sessionId);
        if (session != null) {
            log.info("会话删除: sessionId={}", sessionId);
        }
    }

    /**
     * 定时清理过期会话
     */
    @Scheduled(fixedRate = 300000) // 每5分钟执行一次
    public void cleanExpiredSessions() {
        long now = System.currentTimeMillis();
        int before = sessionMap.size();

        sessionMap.entrySet().removeIf(entry -> {
            MobileUploadSession session = entry.getValue();
            boolean expired = now > session.getExpireTime();
            if (expired) {
                log.info("清理过期会话: sessionId={}", entry.getKey());
            }
            return expired;
        });

        int after = sessionMap.size();
        if (before - after > 0) {
            log.info("清理过期会话完成: 清理了 {} 个，剩余 {} 个", before - after, after);
        }
    }

    /**
     * 生成会话ID
     */
    private String generateSessionId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    /**
     * 获取所有活跃会话数量（用于监控）
     */
    public int getActiveSessionCount() {
        return sessionMap.size();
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
}
