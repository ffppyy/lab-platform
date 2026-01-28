package com.lab.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 论文认领DTO（包含用户信息）
 *
 * @author lab
 */
@Data
@ApiModel(value = "论文认领DTO")
public class PublicationClaimDTO {

    @ApiModelProperty("关联ID")
    private Long id;

    @ApiModelProperty("论文ID")
    private Long publicationId;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("用户名")
    private String userName;

    @ApiModelProperty("用户头像")
    private String userAvatar;

    @ApiModelProperty("作者顺序")
    private Integer authorOrder;

    @ApiModelProperty("是否通讯作者")
    private Boolean isCorresponding;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;
}
