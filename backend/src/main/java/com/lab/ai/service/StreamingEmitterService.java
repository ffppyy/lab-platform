package com.lab.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.ai.dto.SSEMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.function.Consumer;

/**
 * SSE 消息发送服务
 * 用于向客户端推送流式 AI 分析过程
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StreamingEmitterService {

    private final ObjectMapper objectMapper;

    /**
     * 创建 SSE 连接（5分钟超时）
     */
    public SseEmitter createEmitter() {
        return createEmitter(300000L);
    }

    /**
     * 创建 SSE 连接
     *
     * @param timeoutMs 超时时间（毫秒）
     */
    public SseEmitter createEmitter(long timeoutMs) {
        SseEmitter emitter = new SseEmitter(timeoutMs);

        // 设置完成和超时回调
        emitter.onCompletion(() -> {
            log.info("SSE 连接完成");
        });

        emitter.onTimeout(() -> {
            log.warn("SSE 连接超时");
            try {
                emitter.complete();
            } catch (Exception e) {
                log.error("关闭超时连接失败", e);
            }
        });

        emitter.onError((ex) -> {
            log.error("SSE 连接错误", ex);
        });

        return emitter;
    }

    /**
     * 发送步骤开始
     *
     * @param emitter     SSE 发送器
     * @param stepName    步骤名称
     * @param description 步骤描述
     */
    public void sendStepStart(SseEmitter emitter, String stepName, String description) {
        try {
            SSEMessage message = SSEMessage.stepStart(stepName, description);
            sendEvent(emitter, "step_start", message);
            log.debug("发送步骤开始: {}", stepName);
        } catch (Exception e) {
            log.error("发送步骤开始失败: {}", stepName, e);
        }
    }

    /**
     * 发送步骤进度
     *
     * @param emitter  SSE 发送器
     * @param stepName 步骤名称
     * @param progress 进度 0-100
     */
    public void sendStepProgress(SseEmitter emitter, String stepName, int progress) {
        try {
            SSEMessage message = SSEMessage.stepProgress(stepName, progress);
            sendEvent(emitter, "step_progress", message);
            log.debug("发送步骤进度: {} - {}%", stepName, progress);
        } catch (Exception e) {
            log.error("发送步骤进度失败: {}", stepName, e);
        }
    }

    /**
     * 发送步骤完成
     *
     * @param emitter     SSE 发送器
     * @param stepName    步骤名称
     * @param description 完成描述
     */
    public void sendStepComplete(SseEmitter emitter, String stepName, String description) {
        try {
            SSEMessage message = SSEMessage.stepComplete(stepName, description);
            sendEvent(emitter, "step_complete", message);
            log.debug("发送步骤完成: {}", stepName);
        } catch (Exception e) {
            log.error("发送步骤完成失败: {}", stepName, e);
        }
    }

    /**
     * 发送步骤信息消息（如字符数、维度等）
     *
     * @param emitter SSE 发送器
     * @param message 信息消息
     */
    public void sendStepMessage(SseEmitter emitter, String message) {
        try {
            SSEMessage msg = SSEMessage.stepMessage(message);
            sendEvent(emitter, "step_message", msg);
            log.debug("发送步骤消息: {}", message);
        } catch (Exception e) {
            log.error("发送步骤消息失败", e);
        }
    }

    /**
     * 发送内容分块（流式）
     *
     * @param emitter SSE 发送器
     * @param content  内容分块
     */
    public void sendContentChunk(SseEmitter emitter, String content) {
        try {
            SSEMessage message = SSEMessage.contentChunk(content);
            sendEvent(emitter, "content_chunk", message);
            log.debug("发送内容分块: {} chars", content != null ? content.length() : 0);
        } catch (Exception e) {
            log.error("发送内容分块失败", e);
        }
    }

    /**
     * 发送完成
     *
     * @param emitter SSE 发送器
     * @param data    最终数据
     */
    public void sendDone(SseEmitter emitter, Map<String, Object> data) {
        try {
            SSEMessage message = SSEMessage.done(data);
            sendEvent(emitter, "done", message);
            emitter.complete();
            log.info("发送完成消息");
        } catch (Exception e) {
            log.error("发送完成消息失败", e);
            try {
                emitter.completeWithError(e);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 发送错误
     *
     * @param emitter     SSE 发送器
     * @param error       错误信息
     */
    public void sendError(SseEmitter emitter, String error) {
        try {
            SSEMessage message = SSEMessage.error(error);
            sendEvent(emitter, "error", message);
            emitter.completeWithError(new RuntimeException(error));
            log.error("发送错误消息: {}", error);
        } catch (Exception e) {
            log.error("发送错误消息失败", e);
            try {
                emitter.completeWithError(e);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 发送事件
     *
     * @param emitter SSE 发送器
     * @param name    事件名称
     * @param data    数据
     */
    private void sendEvent(SseEmitter emitter, String name, SSEMessage data) {
        try {
            emitter.send(SseEmitter.event()
                    .name(name)
                    .data(data));
        } catch (IOException e) {
            log.error("发送 SSE 事件失败: {}", name, e);
            throw new RuntimeException("发送消息失败", e);
        }
    }
}
