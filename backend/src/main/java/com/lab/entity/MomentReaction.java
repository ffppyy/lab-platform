package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 动态表情反应实体
 *
 * @author lab
 */
@Data
@TableName("moment_reaction")
@ApiModel(value = "动态表情反应")
public class MomentReaction implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("反应ID")
    private Long id;

    @ApiModelProperty("动态ID")
    private Long momentId;

    @ApiModelProperty("反应者ID")
    private Long userId;

    @ApiModelProperty("反应类型: like, love, fire, celebrate, surprised")
    private String reactionType;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;
}
