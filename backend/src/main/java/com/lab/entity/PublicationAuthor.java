package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 论文-作者关联表
 *
 * @author lab
 */
@Data
@TableName("publication_author")
@ApiModel(value = "论文-作者关联")
public class PublicationAuthor implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("关联ID")
    private Long id;

    @ApiModelProperty("论文ID")
    private Long publicationId;

    @ApiModelProperty("作者ID")
    private Long authorId;

    @ApiModelProperty("作者顺序")
    private Integer authorOrder;

    @ApiModelProperty("是否通讯作者")
    private Boolean isCorresponding;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;
}
