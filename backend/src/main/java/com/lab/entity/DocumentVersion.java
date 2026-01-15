package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文档版本历史实体
 *
 * @author lab
 */
@Data
@TableName("document_version")
@ApiModel(value = "文档版本历史")
public class DocumentVersion implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("版本ID")
    private Long id;

    @ApiModelProperty("文档ID")
    private Long documentId;

    @ApiModelProperty("版本号")
    private Integer versionNumber;

    @ApiModelProperty("内容快照")
    private String content;

    @ApiModelProperty("变更说明")
    private String changeLog;

    @ApiModelProperty("创建者ID")
    private Long createdBy;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("创建者姓名")
    @JsonProperty("creatorName")
    private String creatorName;

    @TableField(exist = false)
    @ApiModelProperty("是否为当前版本")
    @JsonProperty("isCurrent")
    private Boolean isCurrent;

    @TableField(exist = false)
    @ApiModelProperty("修改摘要（与前一版本的差异）")
    @JsonProperty("diffSummary")
    private String diffSummary;

    // ========== 数据库字段 ==========

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;
}
