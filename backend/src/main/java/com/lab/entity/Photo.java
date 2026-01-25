package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 相册照片实体
 *
 * @author lab
 */
@Data
@TableName(value = "photo", autoResultMap = true)
@ApiModel(value = "照片")
public class Photo implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("照片ID")
    private Long id;

    @ApiModelProperty("上传者ID")
    private Long userId;

    @ApiModelProperty("照片标题")
    private String title;

    @ApiModelProperty("照片描述")
    private String description;

    @ApiModelProperty("照片URL")
    private String url;

    @ApiModelProperty("缩略图URL")
    private String thumbnailUrl;

    @ApiModelProperty("分类：activity-团建活动, seminar-学术研讨, graduation-毕业季, daily-日常瞬间, award-荣誉时刻")
    private String category;

    @ApiModelProperty("拍摄日期")
    private LocalDateTime photoDate;

    @ApiModelProperty("文件大小(字节)")
    private Long fileSize;

    @ApiModelProperty("图片宽度")
    private Integer width;

    @ApiModelProperty("图片高度")
    private Integer height;

    @ApiModelProperty("查看次数")
    private Integer viewCount;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("上传者昵称")
    @JsonProperty("uploaderName")
    private String uploaderName;

    @TableField(exist = false)
    @ApiModelProperty("上传者头像")
    @JsonProperty("uploaderAvatar")
    private String uploaderAvatar;
}
