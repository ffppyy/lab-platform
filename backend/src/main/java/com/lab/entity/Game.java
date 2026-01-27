package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 游戏实体
 */
@Data
@TableName("game")
@ApiModel(value = "游戏")
public class Game implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("游戏名称")
    private String name;

    @ApiModelProperty("类型：board-桌游, mobile-手游, pc-端游, console-主机, other-其他")
    private String type;

    @ApiModelProperty("游戏简介")
    private String description;

    @ApiModelProperty("封面图片")
    private String coverImage;

    @ApiModelProperty("最少玩家数")
    private Integer minPlayers;

    @ApiModelProperty("最多玩家数")
    private Integer maxPlayers;

    @ApiModelProperty("游戏时长")
    private String playTime;

    @ApiModelProperty("难度")
    private String difficulty;

    @ApiModelProperty("平台")
    private String platform;

    @ApiModelProperty("标签")
    private String tags;

    @ApiModelProperty("实验室是否拥有")
    private Integer ownedByLab;

    @ApiModelProperty("私人拥有者ID")
    private Long ownerUserId;

    @ApiModelProperty("存放位置")
    private String location;

    @ApiModelProperty("想玩人数")
    private Integer wantPlayCount;

    @ApiModelProperty("添加者ID")
    private Long createdBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    // ========== 非数据库字段 ==========

    @TableField(exist = false)
    @JsonProperty("creatorName")
    private String creatorName;

    @TableField(exist = false)
    @JsonProperty("creatorAvatar")
    private String creatorAvatar;

    @TableField(exist = false)
    @JsonProperty("ownerName")
    private String ownerName;

    @TableField(exist = false)
    @JsonProperty("isWantPlay")
    private Boolean isWantPlay;
}
