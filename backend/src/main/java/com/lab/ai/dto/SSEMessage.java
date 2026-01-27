package com.lab.ai.dto;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * SSE 消息格式
 */
@Data
public class SSEMessage {
    /**
     * 事件类型
     */
    private String type;

    /**
     * 当前步骤名称
     */
    private String step;

    /**
     * 进度 0-100
     */
    private Integer progress;

    /**
     * 内容（分块或完整）
     */
    private String content;

    /**
     * 额外数据
     */
    private Map<String, Object> data;

    public SSEMessage() {
        this.data = new HashMap<>();
    }

    public SSEMessage(String type) {
        this();
        this.type = type;
    }

    public static SSEMessage stepStart(String step, String content) {
        SSEMessage msg = new SSEMessage(SSEEventType.STEP_START.name());
        msg.setStep(step);
        msg.setContent(content);
        return msg;
    }

    public static SSEMessage stepProgress(String step, int progress) {
        SSEMessage msg = new SSEMessage(SSEEventType.STEP_PROGRESS.name());
        msg.setStep(step);
        msg.setProgress(progress);
        return msg;
    }

    public static SSEMessage stepComplete(String step, String content) {
        SSEMessage msg = new SSEMessage(SSEEventType.STEP_COMPLETE.name());
        msg.setStep(step);
        msg.setContent(content);
        return msg;
    }

    public static SSEMessage stepMessage(String content) {
        SSEMessage msg = new SSEMessage(SSEEventType.STEP_MESSAGE.name());
        msg.setContent(content);
        return msg;
    }

    public static SSEMessage contentChunk(String content) {
        SSEMessage msg = new SSEMessage(SSEEventType.CONTENT_CHUNK.name());
        msg.setContent(content);
        return msg;
    }

    public static SSEMessage error(String content) {
        SSEMessage msg = new SSEMessage(SSEEventType.ERROR.name());
        msg.setContent(content);
        return msg;
    }

    public static SSEMessage done(Map<String, Object> data) {
        SSEMessage msg = new SSEMessage(SSEEventType.DONE.name());
        msg.setData(data);
        return msg;
    }
}
