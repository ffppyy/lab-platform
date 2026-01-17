package com.lab.dto;

import com.lab.entity.Publication;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户论文DTO（包含用户与论文的关联信息）
 *
 * @author lab
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "用户论文DTO")
public class UserPublicationDTO extends Publication {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("作者顺序")
    private Integer authorOrder;

    @ApiModelProperty("是否第一作者")
    private Boolean isFirstAuthor;

    @ApiModelProperty("是否通讯作者")
    private Boolean isCorrespondingAuthor;

    @ApiModelProperty("贡献类型：author-作者, supervisor-导师, collaborator-合作者")
    private String contributionType;
}
