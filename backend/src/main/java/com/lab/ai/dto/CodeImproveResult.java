package com.lab.ai.dto;

import lombok.Data;

import java.util.List;

/**
 * 代码改进结果
 */
@Data
public class CodeImproveResult {
    private String originalCode;
    private String improvedCode;
    private List<CodeChange> changes;
    private List<PaperReference> references;
    private String explanation;
}
