package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文档评论实体
 *
 * @author lab
 */
@Data
@TableName("doc_comment")
@ApiModel(value = "文档评论")
public class DocComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("评论ID")
    private Long id;

    @ApiModelProperty("文档ID")
    private Long documentId;

    @ApiModelProperty("评论者ID")
    private Long userId;

    @ApiModelProperty("被回复的评论ID（顶级评论为0）")
    private Long parentId;

    @ApiModelProperty("评论内容")
    private String content;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("用户名（关联user表）")
    private String username;

    @TableField(exist = false)
    @ApiModelProperty("昵称（关联user表）")
    private String nickname;

    @TableField(exist = false)
    @ApiModelProperty("真实姓名（关联user表）")
    private String realName;

    @TableField(exist = false)
    @ApiModelProperty("用户头像（关联user_profile表）")
    private String avatar;

    @TableField(exist = false)
    @ApiModelProperty("文档标题（关联document表）")
    private String documentTitle;
}
