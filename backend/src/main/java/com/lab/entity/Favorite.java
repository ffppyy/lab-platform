package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 收藏实体
 *
 * @author lab
 */
@Data
@TableName("moment_favorite")
@ApiModel(value = "收藏")
public class Favorite implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("收藏ID")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("动态ID")
    private Long momentId;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("动态内容（关联moment表）")
    private String momentContent;
}
