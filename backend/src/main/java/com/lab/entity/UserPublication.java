package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户-论文关联表
 *
 * @author lab
 */
@Data
@TableName("user_publication")
@ApiModel(value = "用户-论文关联")
public class UserPublication implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("关联ID")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("论文ID")
    private Long publicationId;

    @ApiModelProperty("作者顺序")
    private Integer authorOrder;

    @ApiModelProperty("是否第一作者")
    private Boolean isFirstAuthor;

    @ApiModelProperty("是否通讯作者")
    private Boolean isCorrespondingAuthor;

    @ApiModelProperty("贡献类型：author-作者, supervisor-导师, collaborator-合作者")
    private String contributionType;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
