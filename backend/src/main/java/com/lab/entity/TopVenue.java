package com.lab.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 顶刊/顶会配置实体
 *
 * @author lab
 */
@Data
@TableName("top_venue")
@ApiModel(value = "TopVenue对象")
public class TopVenue {

    @ApiModelProperty("ID")
    @TableId(type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("期刊/会议名称")
    private String name;

    @ApiModelProperty("类型：journal-期刊, conference-会议")
    private String type;

    @ApiModelProperty("学科领域")
    private String field;

    @ApiModelProperty("级别：A-顶类, B-一类, C-二类")
    private String tier;

    @ApiModelProperty("基础分（第一作者得分）")
    private Integer baseScore;

    @ApiModelProperty("是否启用")
    private Boolean isActive;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
