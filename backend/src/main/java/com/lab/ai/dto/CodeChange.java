package com.lab.ai.dto;

import lombok.Data;

/**
 * 代码改动
 */
@Data
public class CodeChange {
    private String type;
    private String description;
    private String location;
}
