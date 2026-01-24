package com.lab.ai.dto;

import com.lab.ai.service.CodeAnalysisService;
import lombok.Data;

import java.util.List;

/**
 * 代码分析响应DTO
 */
@Data
public class CodeAnalysisResponse {
    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 模型类型
     */
    private String modelType;

    /**
     * 任务类型
     */
    private String taskType;

    /**
     * 框架
     */
    private String framework;

    /**
     * 具体模型名称
     */
    private String modelName;

    /**
     * 输入形状
     */
    private String inputShape;

    /**
     * 是否包含训练代码
     */
    private Boolean hasTrainingCode;

    /**
     * 主要组件列表
     */
    private List<String> components;

    /**
     * 代码功能简述
     */
    private String summary;

    /**
     * 改进建议
     */
    private ImprovementSuggestion suggestion;

    /**
     * 错误信息
     */
    private String error;

    /**
     * 改进建议
     */
    @Data
    public static class ImprovementSuggestion {
        private String recommendedCategory;
        private String reason;
        private List<String> specificMethods;
        private String expectedImprovement;
    }

    public static CodeAnalysisResponse success(CodeAnalysisService.CodeAnalysisResult analysis) {
        CodeAnalysisResponse response = new CodeAnalysisResponse();
        response.setSuccess(true);
        response.setModelType(analysis.getModelType());
        response.setTaskType(analysis.getTaskType());
        response.setFramework(analysis.getFramework());
        response.setModelName(analysis.getModelName());
        response.setInputShape(analysis.getInputShape());
        response.setHasTrainingCode(analysis.getHasTrainingCode());
        response.setComponents(analysis.getComponents());
        response.setSummary(analysis.getSummary());
        return response;
    }

    public static CodeAnalysisResponse failure(String error) {
        CodeAnalysisResponse response = new CodeAnalysisResponse();
        response.setSuccess(false);
        response.setError(error);
        return response;
    }
}
