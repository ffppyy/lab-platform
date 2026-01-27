package com.lab.ai.dto;

import lombok.Data;

import java.util.List;

/**
 * 代码分析结果
 */
@Data
public class CodeAnalysis {
    private String modelType;
    private String taskType;
    private List<String> components;
    private String framework;
    private List<ImprovementSuggestion> improvementSuggestions;
}
