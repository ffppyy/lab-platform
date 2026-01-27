package com.lab.ai.dto;

/**
 * SSE 事件类型
 */
public enum SSEEventType {
    /**
     * 步骤开始
     */
    STEP_START,

    /**
     * 步骤进度
     */
    STEP_PROGRESS,

    /**
     * 步骤完成
     */
    STEP_COMPLETE,

    /**
     * 步骤信息消息（如字符数、维度等）
     */
    STEP_MESSAGE,

    /**
     * 内容分块（流式文本）
     */
    CONTENT_CHUNK,

    /**
     * 错误消息
     */
    ERROR,

    /**
     * 完成
     */
    DONE
}
