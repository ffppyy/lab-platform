package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论实体
 *
 * @author lab
 */
@Data
@TableName("comment")
@ApiModel(value = "评论")
public class Comment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("评论ID")
    private Long id;

    @ApiModelProperty("动态ID")
    private Long momentId;

    @ApiModelProperty("评论者ID")
    private Long userId;

    @ApiModelProperty("被回复的评论ID（顶级评论为null）")
    private Long parentId;

    @ApiModelProperty("被回复的用户ID（顶级评论为null）")
    private Long replyToUserId;

    @ApiModelProperty("评论内容")
    private String content;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("用户名（关联user表）")
    private String username;

    @TableField(exist = false)
    @ApiModelProperty("真实姓名（关联user表）")
    private String realName;

    @TableField(exist = false)
    @ApiModelProperty("用户头像（关联user_profile表）")
    private String avatar;

    @TableField(exist = false)
    @ApiModelProperty("被回复用户名（关联user表）")
    private String replyToUsername;

    @TableField(exist = false)
    @ApiModelProperty("回复列表")
    private List<Comment> replyComments;
}
