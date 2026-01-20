package com.lab.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.dto.MobileUploadImage;
import com.lab.dto.MobileUploadSession;
import com.lab.service.MobileUploadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 移动端上传 WebSocket 处理器
 * 用于实时推送图片上传状态
 *
 * @author lab
 */
@Slf4j
@Component
public class MobileUploadWebSocketHandler extends TextWebSocketHandler {

    @Resource
    private MobileUploadService mobileUploadService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * sessionId -> WebSocketSession 映射
     * 每个上传会话对应一个 WebSocket 连接
     */
    private final ConcurrentHashMap<String, WebSocketSession> sessionMap = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket 连接建立: sessionId={}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            Map<String, Object> msg = objectMapper.readValue(message.getPayload(), Map.class);
            String type = (String) msg.get("type");

            log.debug("收到 WebSocket 消息: type={}", type);

            switch (type) {
                case "subscribe":
                    // 订阅上传会话
                    String sessionId = (String) msg.get("sessionId");
                    if (sessionId != null) {
                        sessionMap.put(sessionId, session);
                        log.info("订阅上传会话: sessionId={}", sessionId);

                        // 发送当前会话状态
                        sendCurrentSessionState(sessionId, session);
                    }
                    break;

                case "unsubscribe":
                    // 取消订阅
                    String unsubscribeSid = (String) msg.get("sessionId");
                    if (unsubscribeSid != null) {
                        sessionMap.remove(unsubscribeSid);
                        log.info("取消订阅上传会话: sessionId={}", unsubscribeSid);
                    }
                    break;

                case "ping":
                    // 心跳
                    sendMessage(session, createMessage("pong", null));
                    break;

                default:
                    log.warn("未知消息类型: {}", type);
            }
        } catch (Exception e) {
            log.error("处理 WebSocket 消息失败: {}", message.getPayload(), e);
            sendError(session, "消息处理失败: " + e.getMessage());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("WebSocket 连接关闭: sessionId={}, status={}", session.getId(), status);

        // 从映射中移除
        sessionMap.entrySet().removeIf(entry -> entry.getValue().getId().equals(session.getId()));
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket 传输错误: sessionId={}", session.getId(), exception);

        // 移除出错的连接
        sessionMap.entrySet().removeIf(entry -> {
            boolean shouldRemove = entry.getValue().getId().equals(session.getId());
            if (shouldRemove) {
                log.info("移除出错连接的会话: sessionId={}", entry.getKey());
            }
            return shouldRemove;
        });
    }

    /**
     * 发送当前会话状态
     */
    private void sendCurrentSessionState(String sessionId, WebSocketSession session) throws IOException {
        MobileUploadSession uploadSession = mobileUploadService.getSession(sessionId);
        if (uploadSession != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("sessionId", sessionId);
            data.put("images", uploadSession.getImages());
            data.put("status", uploadSession.getStatus());
            sendMessage(session, createMessage("session_state", data));
        }
    }

    /**
     * 发送图片上传通知
     * 当手机上传图片后调用此方法
     */
    public void notifyImageUploaded(String sessionId, MobileUploadImage image) {
        WebSocketSession session = sessionMap.get(sessionId);
        if (session != null && session.isOpen()) {
            try {
                Map<String, Object> data = new HashMap<>();
                data.put("sessionId", sessionId);
                data.put("image", image);

                sendMessage(session, createMessage("image_uploaded", data));
                log.debug("发送图片上传通知: sessionId={}, imageId={}", sessionId, image.getImageId());
            } catch (Exception e) {
                log.error("发送图片上传通知失败: sessionId={}", sessionId, e);
            }
        }
    }

    /**
     * 发送图片删除通知
     */
    public void notifyImageDeleted(String sessionId, String imageId) {
        WebSocketSession session = sessionMap.get(sessionId);
        if (session != null && session.isOpen()) {
            try {
                Map<String, Object> data = new HashMap<>();
                data.put("sessionId", sessionId);
                data.put("imageId", imageId);

                sendMessage(session, createMessage("image_deleted", data));
                log.debug("发送图片删除通知: sessionId={}, imageId={}", sessionId, imageId);
            } catch (Exception e) {
                log.error("发送图片删除通知失败: sessionId={}", sessionId, e);
            }
        }
    }

    /**
     * 发送会话完成通知
     */
    public void notifySessionCompleted(String sessionId) {
        WebSocketSession session = sessionMap.get(sessionId);
        if (session != null && session.isOpen()) {
            try {
                MobileUploadSession uploadSession = mobileUploadService.getSession(sessionId);

                Map<String, Object> data = new HashMap<>();
                data.put("sessionId", sessionId);
                if (uploadSession != null) {
                    data.put("images", uploadSession.getImages());
                }

                sendMessage(session, createMessage("session_completed", data));
                log.debug("发送会话完成通知: sessionId={}", sessionId);
            } catch (Exception e) {
                log.error("发送会话完成通知失败: sessionId={}", sessionId, e);
            }
        }
    }

    /**
     * 发送消息
     */
    private void sendMessage(WebSocketSession session, Map<String, Object> message) throws IOException {
        if (session.isOpen()) {
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        }
    }

    /**
     * 创建消息
     */
    private Map<String, Object> createMessage(String type, Object data) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", type);
        message.put("data", data);
        message.put("timestamp", System.currentTimeMillis());
        return message;
    }

    /**
     * 发送错误消息
     */
    private void sendError(WebSocketSession session, String error) throws IOException {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "error");
        message.put("message", error);
        message.put("timestamp", System.currentTimeMillis());
        sendMessage(session, message);
    }
}
