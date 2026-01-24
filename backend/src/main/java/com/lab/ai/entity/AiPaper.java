package com.lab.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 论文库实体
 */
@Data
@TableName("ai_paper")
public class AiPaper {

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 论文标题
     */
    private String title;

    /**
     * 摘要
     */
    @TableField("abstract")
    private String abstractText;

    /**
     * 作者
     */
    private String authors;

    /**
     * 发表会议/期刊
     */
    private String venue;

    /**
     * 发表年份
     */
    private Integer year;

    /**
     * 方法名称
     */
    private String methodName;

    /**
     * 方法描述
     */
    private String methodDescription;

    /**
     * 方法类别
     */
    private String methodCategory;

    /**
     * 关键创新点
     */
    private String keyInnovations;

    /**
     * PDF存储路径
     */
    private String pdfPath;

    /**
     * PDF下载链接
     */
    private String pdfUrl;

    /**
     * 来源
     */
    private String source;

    /**
     * 使用次数
     */
    private Integer usageCount;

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

    /**
     * 逻辑删除标记
     */
    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}
