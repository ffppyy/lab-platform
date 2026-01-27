package com.lab.ai.dto;

import lombok.Data;

/**
 * AI提取的核心代码
 */
@Data
public class CoreCode {
    /**
     * 代码功能描述
     */
    private String description;

    /**
     * 代码内容
     */
    private String code;
}
