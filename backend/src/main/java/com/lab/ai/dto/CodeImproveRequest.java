package com.lab.ai.dto;

import lombok.Data;

/**
 * 代码改进请求
 */
@Data
public class CodeImproveRequest {
    /**
     * 用户代码
     */
    private String userCode;

    /**
     * 编程语言
     */
    private String language;

    /**
     * 深度学习框架
     */
    private String framework;

    /**
     * 改进目标（可选）：attention, loss, architecture, training
     */
    private String improveTarget;

    /**
     * 任务描述（可选）
     */
    private String taskDescription;
}
