package com.lab.ai.dto;

import lombok.Data;

/**
 * 参考论文
 */
@Data
public class PaperReference {
    private Long paperId;
    private String title;
    private String methodName;
    private String methodDescription;
    private Integer year;
    private String codeSnippet;
}
