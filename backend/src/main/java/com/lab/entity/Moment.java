package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 动态实体
 *
 * @author lab
 */
@Data
@TableName(value = "moment", autoResultMap = true)
@ApiModel(value = "动态")
public class Moment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("动态ID")
    private Long id;

    @ApiModelProperty("发布者ID")
    private Long userId;

    @ApiModelProperty("文字内容")
    private String content;

    @TableField(typeHandler = JacksonTypeHandler.class)
    @ApiModelProperty("图片URL数组")
    private String images;

    @ApiModelProperty("分享链接")
    private String linkUrl;

    @ApiModelProperty("链接标题")
    private String linkTitle;

    @ApiModelProperty("链接描述")
    private String linkDesc;

    @ApiModelProperty("链接预览图")
    private String linkImage;

    @ApiModelProperty("话题标签")
    private String topic;

    @TableField(typeHandler = JacksonTypeHandler.class)
    @ApiModelProperty("@提及的用户ID数组")
    private String mentions;

    @ApiModelProperty("是否置顶")
    private Integer isPinned;

    @ApiModelProperty("是否匿名：0-否 1-是")
    private Integer isAnonymous;

    @ApiModelProperty("匿名令牌：用于验证匿名内容的删除权限")
    private String anonymousToken;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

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
}
