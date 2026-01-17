package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 语录评论实体
 *
 * @author lab
 */
@Data
@TableName("quote_comment")
@ApiModel(value = "语录评论")
public class QuoteComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("评论ID")
    private Long id;

    @ApiModelProperty("语录ID")
    private Long quoteId;

    @ApiModelProperty("评论者ID")
    private Long userId;

    @ApiModelProperty("被回复的评论ID（顶级评论为null）")
    private Long parentId;

    @ApiModelProperty("被回复的用户ID（顶级评论为null）")
    private Long replyToUserId;

    @ApiModelProperty("评论内容")
    private String content;

    @ApiModelProperty("是否匿名：0-否 1-是")
    private Integer isAnonymous;

    @ApiModelProperty("匿名令牌：用于验证匿名评论的删除权限")
    private String anonymousToken;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("用户名（关联user表）")
    @JsonProperty("username")
    private String username;

    @TableField(exist = false)
    @ApiModelProperty("昵称（关联user表）")
    @JsonProperty("nickname")
    private String nickname;

    @TableField(exist = false)
    @ApiModelProperty("真实姓名（关联user表）")
    @JsonProperty("realName")
    private String realName;

    @TableField(exist = false)
    @ApiModelProperty("用户头像（关联user_profile表）")
    @JsonProperty("avatar")
    private String avatar;

    @TableField(exist = false)
    @ApiModelProperty("被回复用户名（关联user表）")
    @JsonProperty("replyToUsername")
    private String replyToUsername;

    @TableField(exist = false)
    @ApiModelProperty("回复列表")
    @JsonProperty("replyComments")
    private List<QuoteComment> replyComments;

    @TableField(exist = false)
    @ApiModelProperty("语录内容（关联user_quote表）")
    @JsonProperty("quoteContent")
    private String quoteContent;
}
