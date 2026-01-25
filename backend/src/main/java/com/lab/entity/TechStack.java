package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 技术栈实体
 *
 * @author lab
 */
@Data
@TableName(value = "tech_stack", autoResultMap = true)
@ApiModel(value = "技术栈")
public class TechStack implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("技术栈ID")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("技术名称")
    private String name;

    @ApiModelProperty("图标名称或URL")
    private String icon;

    @ApiModelProperty("背景颜色")
    private String background;

    @ApiModelProperty("分类：frontend-前端, backend-后端, database-数据库, devops-运维, tool-工具, design-设计")
    private String category;

    @ApiModelProperty("熟练度(0-100)")
    private Integer proficiency;

    @ApiModelProperty("排序权重")
    private Integer sortOrder;

    @ApiModelProperty("是否显示：0-否 1-是")
    private Integer isShow;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
