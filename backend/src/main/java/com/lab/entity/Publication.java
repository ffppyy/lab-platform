package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 论文/成果实体
 *
 * @author lab
 */
@Data
@TableName("publication")
@ApiModel(value = "论文/成果")
public class Publication implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("论文ID")
    private Long id;

    @ApiModelProperty("标题")
    private String title;

    @ApiModelProperty("作者列表（JSON）")
    private String authors;

    @TableField("abstract")
    @ApiModelProperty("摘要")
    private String abstractContent;

    @ApiModelProperty("发表期刊/会议")
    private String venue;

    @ApiModelProperty("发表日期")
    private LocalDate publicationDate;

    @ApiModelProperty("DOI号")
    private String doi;

    @ApiModelProperty("arXiv号")
    private String arxivId;

    @ApiModelProperty("被引次数")
    private Integer citationCount;

    @ApiModelProperty("PDF链接")
    private String pdfUrl;

    @ApiModelProperty("代码仓库链接")
    private String codeUrl;

    @ApiModelProperty("数据集链接")
    private String datasetUrl;

    @ApiModelProperty("项目主页")
    private String projectUrl;

    @ApiModelProperty("类型：journal-期刊, conference-会议, preprint-预印本, other-其他")
    private String type;

    @ApiModelProperty("状态：published-已发表, in_review-在审, prepared-准备中")
    private String status;

    @ApiModelProperty("关键词")
    private String keywords;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
