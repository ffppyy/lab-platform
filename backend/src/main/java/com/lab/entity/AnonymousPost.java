package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 匿名帖子实体
 *
 * @author lab
 */
@Data
@TableName("anonymous_post")
@ApiModel(value = "匿名帖子")
public class AnonymousPost implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("帖子ID")
    private Long id;

    @ApiModelProperty("类型：question-提问, venting-吐槽, suggestion-建议")
    private String type;

    @ApiModelProperty("内容")
    private String content;

    @ApiModelProperty("标签（JSON数组）")
    private String tags;

    @ApiModelProperty("赞同数")
    private Integer upvoteCount;

    @ApiModelProperty("反对数")
    private Integer downvoteCount;

    @ApiModelProperty("评论数")
    private Integer commentCount;

    @ApiModelProperty("举报次数")
    private Integer reportCount;

    @ApiModelProperty("状态：visible-可见, hidden-隐藏, processed-已处理")
    private String status;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
