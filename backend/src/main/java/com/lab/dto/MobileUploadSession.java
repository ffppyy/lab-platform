package com.lab.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 移动端上传会话
 *
 * @author lab
 */
@Data
@ApiModel(value = "移动端上传会话")
public class MobileUploadSession implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("会话ID")
    private String sessionId;

    @ApiModelProperty("创建时间")
    private Long createTime;

    @ApiModelProperty("过期时间")
    private Long expireTime;

    @ApiModelProperty("已上传的图片列表")
    private List<MobileUploadImage> images;

    @ApiModelProperty("会话状态: active-活跃, completed-已完成, expired-已过期")
    private String status;

    @ApiModelProperty("最大图片数量")
    private Integer maxImages;

    public MobileUploadSession() {
        this.createTime = System.currentTimeMillis();
        this.images = new ArrayList<>();
        this.status = "active";
        this.maxImages = 9;
    }

    public MobileUploadSession(String sessionId, long expireMinutes) {
        this();
        this.sessionId = sessionId;
        this.expireTime = System.currentTimeMillis() + expireMinutes * 60 * 1000;
    }

    /**
     * 检查会话是否过期
     */
    public boolean isExpired() {
        return System.currentTimeMillis() > expireTime;
    }

    /**
     * 检查是否可以继续添加图片
     */
    public boolean canAddImage() {
        return "active".equals(status) && images.size() < maxImages;
    }
}
