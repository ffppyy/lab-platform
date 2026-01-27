package com.lab.ai.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 论文参考代码信息
 */
@Data
public class PaperCodeInfo {
    private Long id;
    private Long paperId;
    private String sourceType;        // upload, github
    private String sourceUrl;
    private String storagePath;
    private String language;          // python, cpp, java
    private String framework;         // pytorch, tensorflow, jax, paddle
    private String description;
    private Boolean isIndexed;
    private Integer fileCount;
    private Integer chunkCount;
    private LocalDateTime createdAt;
}
