package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 导师团队实体
 *
 * @author lab
 */
@Data
@TableName("mentor_group")
@ApiModel(value = "导师团队")
public class MentorGroup implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("团队ID")
    private Long id;

    @ApiModelProperty("团队名称")
    private String name;

    @ApiModelProperty("导师用户ID")
    private Long mentorId;

    @ApiModelProperty("主题色")
    private String color;

    @ApiModelProperty("团队/星系图片URL")
    private String image;

    @ApiModelProperty("团队描述")
    private String description;

    @ApiModelProperty("排序")
    private Integer sortOrder;

    @TableField(exist = false)
    @ApiModelProperty("学生数量（非数据库字段，用于展示）")
    private Integer studentCount;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
