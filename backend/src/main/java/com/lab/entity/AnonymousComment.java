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
 * 匿名评论实体
 *
 * @author lab
 */
@Data
@TableName("anonymous_comment")
@ApiModel(value = "匿名评论")
public class AnonymousComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("评论ID")
    private Long id;

    @ApiModelProperty("帖子ID")
    private Long postId;

    @ApiModelProperty("父评论ID（NULL表示顶级评论）")
    private Long parentId;

    @ApiModelProperty("评论内容")
    private String content;

    @ApiModelProperty("评论者昵称")
    private String nickname;

    @ApiModelProperty("被回复者的昵称")
    private String replyToNickname;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("回复列表")
    @JsonProperty("replyComments")
    private List<AnonymousComment> replyComments;
}
