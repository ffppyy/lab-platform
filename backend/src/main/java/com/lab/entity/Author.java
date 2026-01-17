package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 作者实体
 *
 * @author lab
 */
@Data
@TableName("author")
@ApiModel(value = "作者")
public class Author implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("作者ID")
    private Long id;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("ORCID")
    private String orcid;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("所属机构")
    private String affiliation;

    @ApiModelProperty("是否实验室成员")
    private Boolean isLabMember;

    @ApiModelProperty("用户ID（如果是实验室成员）")
    private Long userId;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
