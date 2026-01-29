package com.lab.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI分析的核心代码实体
 */
@Data
@TableName("ai_core_code")
public class AiCoreCode {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 代码功能描述（AI生成）
     */
    private String description;

    /**
     * 核心代码内容
     */
    private String codeText;

    /**
     * 代码向量（用于RAG检索）
     */
    private Float[] embedding;

    /**
     * 关联的论文ID（可选）
     */
    private Long relatedPaperId;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
