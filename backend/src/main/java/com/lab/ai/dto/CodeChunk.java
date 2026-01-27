package com.lab.ai.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 代码块信息
 */
@Data
public class CodeChunk {
    private Long id;
    private Long paperCodeId;
    private String filePath;
    private String chunkType;         // class, function, config, doc
    private String name;              // 类名/函数名
    private String codeText;
    private String summary;
    private LocalDateTime createdAt;
}
