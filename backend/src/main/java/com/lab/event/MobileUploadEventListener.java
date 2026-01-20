package com.lab.event;

import com.lab.dto.MobileUploadImage;
import com.lab.websocket.MobileUploadWebSocketHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 移动端上传事件监听器
 * 监听上传事件并通过 WebSocket 推送通知
 *
 * @author lab
 */
@Slf4j
@Component
public class MobileUploadEventListener {

    @Resource
    private MobileUploadWebSocketHandler webSocketHandler;

    /**
     * 监听图片上传事件
     */
    @Async
    @EventListener
    public void onImageUploaded(MobileUploadEvent event) {
        if ("image_uploaded".equals(event.getEventType())) {
            log.debug("监听到图片上传事件: sessionId={}", event.getSessionId());
            webSocketHandler.notifyImageUploaded(event.getSessionId(), event.getImage());
        }
    }

    /**
     * 监听图片删除事件
     */
    @Async
    @EventListener
    public void onImageDeleted(MobileUploadEvent event) {
        if ("image_deleted".equals(event.getEventType())) {
            log.debug("监听到图片删除事件: sessionId={}", event.getSessionId());
            webSocketHandler.notifyImageDeleted(event.getSessionId(), event.getImageId());
        }
    }

    /**
     * 监听会话完成事件
     */
    @Async
    @EventListener
    public void onSessionCompleted(MobileUploadEvent event) {
        if ("session_completed".equals(event.getEventType())) {
            log.debug("监听到会话完成事件: sessionId={}", event.getSessionId());
            webSocketHandler.notifySessionCompleted(event.getSessionId());
        }
    }
}
