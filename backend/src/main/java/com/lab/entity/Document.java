package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文档实体
 *
 * @author lab
 */
@Data
@TableName("document")
@ApiModel(value = "文档")
public class Document implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("文档ID")
    private Long id;

    @ApiModelProperty("标题")
    private String title;

    @ApiModelProperty("Markdown内容")
    private String content;

    @ApiModelProperty("分类ID")
    private Long categoryId;

    @ApiModelProperty("作者ID")
    private Long authorId;

    @ApiModelProperty("浏览次数")
    private Integer viewCount;

    @ApiModelProperty("点赞数")
    private Integer likeCount;

    @ApiModelProperty("点踩数")
    private Integer dislikeCount;

    @ApiModelProperty("评论数")
    private Integer commentCount;

    @ApiModelProperty("AI生成的摘要")
    private String summary;

    @ApiModelProperty("是否公开")
    private Integer isPublic;

    @ApiModelProperty("是否置顶")
    private Integer isTop;

    @ApiModelProperty("分类内排序（越大越靠前）")
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("作者用户名（关联user表）")
    private String authorUsername;

    @TableField(exist = false)
    @ApiModelProperty("作者昵称（关联user表）")
    private String authorNickname;

    @TableField(exist = false)
    @ApiModelProperty("作者真实姓名（关联user表）")
    private String authorRealName;

    @TableField(exist = false)
    @ApiModelProperty("作者头像（关联user_profile表）")
    private String authorAvatar;
}
