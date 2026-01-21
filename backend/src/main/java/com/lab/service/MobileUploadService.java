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
        MobileUploadSession session = getSession(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("会话不存在或已过期");
        }

        if (!session.canAddImage()) {
            throw new IllegalArgumentException("最多只能上传" + MAX_IMAGES + "张图片");
        }

        // 验证文件
        if (file.isEmpty()) {
            throw new IllegalArgumentException("请选择文件");
        }

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("只支持图片文件");
        }

        // 验证文件大小
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("文件大小不能超过10MB");
        }

        // 保存文件
        String datePath = new SimpleDateFormat("yyyy/MM/dd").format(new Date());
        String relativePath = "images/mobile/" + datePath + "/";
        String fullPath = uploadPath + relativePath;

        File dir = new File(fullPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 生成文件名
        String originalFilename = file.getOriginalFilename();
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String imageId = UUID.randomUUID().toString();
        String filename = imageId + extension;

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
}
