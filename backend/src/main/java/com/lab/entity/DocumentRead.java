package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文档阅读记录实体
 *
 * @author lab
 */
@Data
@TableName("document_read")
@ApiModel(value = "文档阅读记录")
public class DocumentRead implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("文档ID")
    private Long documentId;

    @ApiModelProperty("首次阅读时间")
    private LocalDateTime readAt;

    @ApiModelProperty("最近阅读时间")
    private LocalDateTime lastReadAt;
}
