package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 音乐实体
 *
 * @author lab
 */
@Data
@TableName("music")
@ApiModel(value = "音乐")
public class Music implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("音乐ID")
    private Long id;

    @ApiModelProperty("歌曲名称")
    private String name;

    @ApiModelProperty("音乐URL")
    private String url;

    @ApiModelProperty("LRC歌词")
    private String lyric;

    @ApiModelProperty("排序")
    private Integer sortOrder;

    @ApiModelProperty("是否启用：0-禁用，1-启用")
    private Boolean isEnabled;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
