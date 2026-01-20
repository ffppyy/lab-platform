package com.lab.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 移动端上传图片信息
 *
 * @author lab
 */
@Data
@ApiModel(value = "移动端上传图片信息")
public class MobileUploadImage implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("图片ID")
    private String imageId;

    @ApiModelProperty("图片URL")
    private String imageUrl;

    @ApiModelProperty("文件名")
    private String filename;

    @ApiModelProperty("文件大小（字节）")
    private Long fileSize;

    @ApiModelProperty("上传时间")
    private Long uploadTime;
}
