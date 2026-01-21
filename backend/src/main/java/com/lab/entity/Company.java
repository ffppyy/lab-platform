package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 企业信息实体
 *
 * @author lab
 */
@Data
@TableName("company")
@ApiModel(value = "企业信息")
public class Company implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("企业ID")
    private Long id;

    @ApiModelProperty("企业名称")
    private String name;

    @ApiModelProperty("企业英文名")
    private String nameEn;

    @ApiModelProperty("企业Logo URL")
    private String logo;

    @ApiModelProperty("行业领域")
    private String industry;

    @ApiModelProperty("企业类型: tech-科技, internet-互联网, finance-金融, research-研究机构, education-教育, government-政府, other-其他")
    private String companyType;

    @ApiModelProperty("企业规模: startup-初创, small-小型, medium-中型, large-大型, giant-巨头")
    private String scale;

    @ApiModelProperty("总部所在地")
    private String location;

    @ApiModelProperty("官网")
    private String website;

    @ApiModelProperty("企业简介")
    private String description;

    @ApiModelProperty("是否知名企业")
    private Integer isFamous;

    @ApiModelProperty("排序权重")
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

    // ========== 统计字段(不在数据库中) ==========

    @TableField(exist = false)
    @ApiModelProperty("该企业校友数量")
    private Integer alumniCount;
}
