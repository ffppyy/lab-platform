package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户语录实体
 *
 * @author lab
 */
@Data
@TableName("user_quote")
@ApiModel(value = "用户语录")
public class UserQuote implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("语录ID")
    private Long id;

    @ApiModelProperty("所属用户ID")
    private Long userId;

    @ApiModelProperty("语录内容")
    private String content;

    @ApiModelProperty("是否匿名发布：0-否 1-是")
    private Integer isAnonymous;

    @ApiModelProperty("匿名令牌：用于验证匿名语录的删除权限")
    private String anonymousToken;

    @ApiModelProperty("创建者ID（可匿名）")
    private Long createdBy;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;
}
