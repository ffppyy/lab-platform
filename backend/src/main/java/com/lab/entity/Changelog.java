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
 * 系统更新日志实体
 *
 * @author lab
 */
@Data
@TableName(value = "changelog", autoResultMap = true)
@ApiModel(value = "更新日志")
public class Changelog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("日志ID")
    private Long id;

    @ApiModelProperty("版本号，如 v2.1.0")
    private String version;

    @ApiModelProperty("更新标题")
    private String title;

    @ApiModelProperty("更新内容（支持Markdown）")
    private String content;

    @ApiModelProperty("类型：feature-新功能, fix-修复, improve-优化, security-安全")
    private String type;

    @ApiModelProperty("发布日期")
    private LocalDate releaseDate;

    @ApiModelProperty("是否重大更新：0-否 1-是")
    private Integer isMajor;

    @ApiModelProperty("创建者ID")
    private Long createdBy;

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

    @TableField(exist = false)
    @ApiModelProperty("创建者头像")
    @JsonProperty("creatorAvatar")
    private String creatorAvatar;
}
