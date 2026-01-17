package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 消息通知实体
 *
 * @author lab
 */
@Data
@TableName("notification")
@ApiModel(value = "消息通知")
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("通知ID")
    private Long id;

    @ApiModelProperty("接收者用户ID")
    private Long userId;

    @ApiModelProperty("消息类型：like-点赞, reply-回复, birthday-生日提醒")
    private String type;

    @ApiModelProperty("消息内容")
    private String content;

    @ApiModelProperty("发送者用户ID，系统消息为NULL")
    private Long senderId;

    @ApiModelProperty("发送者姓名（冗余字段）")
    private String senderName;

    @ApiModelProperty("发送者头像（冗余字段）")
    private String senderAvatar;

    @ApiModelProperty("来源类型：moment-动态, comment-评论, quote-名场面")
    private String sourceType;

    @ApiModelProperty("来源内容ID")
    private Long sourceId;

    @ApiModelProperty("来源内容摘要")
    private String sourceContent;

    @ApiModelProperty("是否已读：0-未读，1-已读")
    private Boolean isRead;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;
}
