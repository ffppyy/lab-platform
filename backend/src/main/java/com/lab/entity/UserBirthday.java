package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户生日信息实体
 *
 * @author lab
 */
@Data
@TableName("user_birthday")
@ApiModel(value = "用户生日信息")
public class UserBirthday implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("生日ID")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("生日月份(1-12)")
    private Integer birthdayMonth;

    @ApiModelProperty("生日日期(1-31)")
    private Integer birthdayDay;

    @ApiModelProperty("是否公开生日")
    private Integer isPublic;

    @ApiModelProperty("是否接收祝福")
    private Integer acceptWishes;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
