package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 生日祝福实体
 *
 * @author lab
 */
@Data
@TableName("birthday_wish")
@ApiModel(value = "生日祝福")
public class BirthdayWish implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("祝福ID")
    private Long id;

    @ApiModelProperty("寿星用户ID")
    private Long userId;

    @ApiModelProperty("发送者ID，NULL表示匿名")
    private Long senderId;

    @ApiModelProperty("祝福内容")
    private String content;

    @ApiModelProperty("祝福年份")
    private Integer wishYear;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("发送者姓名（关联user表）")
    private String senderName;

    @TableField(exist = false)
    @ApiModelProperty("发送者头像（关联user_profile表）")
    private String senderAvatar;
}
