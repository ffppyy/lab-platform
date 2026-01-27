package com.lab.ai.dto;

import lombok.Data;

import java.util.List;

/**
 * AI代码分析结果
 */
@Data
public class CodeAnalysisResult {
    /**
     * 模型类型（如 ResNet, Transformer）
     */
    private String modelType;

    /**
     * 任务类型（如 classification, detection）
     */
    private String taskType;

    /**
     * 框架（如 pytorch, tensorflow）
     */
    private String framework;

    /**
     * 关联的论文ID
     */
    private Long relatedPaperId;

    /**
     * 完整分析文本
     */
    private String fullAnalysis;

    /**
     * 提取的核心代码列表
     */
    private List<CoreCode> coreCodes;
}
