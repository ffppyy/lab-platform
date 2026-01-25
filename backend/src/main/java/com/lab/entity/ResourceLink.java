package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 资源链接实体
 */
@Data
@TableName(value = "resource_link", autoResultMap = true)
@ApiModel(value = "资源链接")
public class ResourceLink implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("链接ID")
    private Long id;

    @ApiModelProperty("链接标题")
    private String title;

    @ApiModelProperty("链接描述")
    private String description;

    @ApiModelProperty("链接地址")
    private String url;

    @ApiModelProperty("链接图标URL")
    private String icon;

    @ApiModelProperty("分类ID")
    private Long categoryId;

    @ApiModelProperty("提交用户ID")
    private Long userId;

    @ApiModelProperty("状态：0-待审核 1-已通过 2-已拒绝")
    private Integer status;

    @ApiModelProperty("是否精选：0-否 1-是")
    private Integer isFeatured;

    @ApiModelProperty("点击次数")
    private Integer clickCount;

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
    @ApiModelProperty("分类名称")
    @JsonProperty("categoryName")
    private String categoryName;

    @TableField(exist = false)
    @ApiModelProperty("分类图标")
    @JsonProperty("categoryIcon")
    private String categoryIcon;

    @TableField(exist = false)
    @ApiModelProperty("分类颜色")
    @JsonProperty("categoryColor")
    private String categoryColor;

    @TableField(exist = false)
    @ApiModelProperty("提交者昵称")
    @JsonProperty("submitterName")
    private String submitterName;
}
