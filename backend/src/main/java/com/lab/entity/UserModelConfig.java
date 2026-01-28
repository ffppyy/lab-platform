package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户AI模型配置实体
 *
 * @author lab
 */
@Data
@TableName("user_model_config")
@ApiModel(value = "用户AI模型配置")
public class UserModelConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("LLM提供商: zhipu,qianfan,deepseek,doubao")
    private String provider;

    @ApiModelProperty("API密钥（AES加密存储）")
    private String apiKey;

    @ApiModelProperty("API基础URL（可选，用于自定义端点）")
    private String baseUrl;

    @ApiModelProperty("模型名称（如：glm-4.5-air）")
    private String modelName;

    @ApiModelProperty("温度参数 (0-2)")
    private BigDecimal temperature;

    @ApiModelProperty("最大Token数")
    private Integer maxTokens;

    @ApiModelProperty("是否启用自定义配置: 0-禁用(使用平台默认), 1-启用")
    private Integer enabled;

    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
