package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统公告实体
 *
 * @author lab
 */
@Data
@TableName("announcement")
@ApiModel(value = "系统公告")
public class Announcement implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("公告ID")
    private Long id;

    @ApiModelProperty("公告标题")
    private String title;

    @ApiModelProperty("公告内容")
    private String content;

    @ApiModelProperty("公告类型：notice-通知, activity-活动, update-更新, important-重要")
    private String type;

    @ApiModelProperty("是否置顶：0-否，1-是")
    private Boolean isTop;

    @ApiModelProperty("是否启用：0-禁用，1-启用")
    private Boolean isEnabled;

    @ApiModelProperty("发布者ID")
    private Long publisherId;

    @ApiModelProperty("发布者姓名")
    private String publisherName;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
