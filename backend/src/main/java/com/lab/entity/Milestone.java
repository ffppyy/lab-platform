package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 大事记/里程碑实体
 *
 * @author lab
 */
@Data
@TableName(value = "milestone", autoResultMap = true)
@ApiModel(value = "里程碑")
public class Milestone implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("里程碑ID")
    private Long id;

    @ApiModelProperty("创建者ID")
    private Long userId;

    @ApiModelProperty("标题")
    private String title;

    @ApiModelProperty("描述内容")
    private String description;

    @ApiModelProperty("分类：award-荣誉奖项, paper-论文发表, project-项目立项, member-人才培养, event-重大事件")
    private String category;

    @ApiModelProperty("事件日期")
    private LocalDate eventDate;

    @ApiModelProperty("图标emoji")
    private String icon;

    @ApiModelProperty("是否高亮：0-否 1-是")
    private Integer isHighlight;

    @ApiModelProperty("排序权重")
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("创建者昵称")
    @JsonProperty("creatorName")
    private String creatorName;
}
