package com.lab.ai.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 用户AI模型配置DTO
 */
@Data
@ApiModel(value = "用户AI模型配置")
public class UserModelConfigDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("LLM提供商: zhipu,qianfan,deepseek,doubao")
    private String provider;

    @ApiModelProperty("API密钥（前端传输明文，后端加密存储）")
    private String apiKey;

    @ApiModelProperty("API基础URL（可选，用于自定义端点）")
    private String baseUrl;

    @ApiModelProperty("模型名称")
    private String modelName;

    @ApiModelProperty("温度参数 (0-2)")
    private BigDecimal temperature;

    @ApiModelProperty("最大Token数")
    private Integer maxTokens;

    @ApiModelProperty("是否启用自定义配置: 0-禁用(使用平台默认), 1-启用")
    private Integer enabled;

    /**
     * 提供商选项
     */
    @Data
    public static class ProviderOption {
        private String value;
        private String label;
        private String defaultModel;
        private String defaultBaseUrl;

        public ProviderOption(String value, String label, String defaultModel, String defaultBaseUrl) {
            this.value = value;
            this.label = label;
            this.defaultModel = defaultModel;
            this.defaultBaseUrl = defaultBaseUrl;
        }
    }

    /**
     * 测试连接请求
     */
    @Data
    @ApiModel(value = "测试LLM连接")
    public static class TestConnectionRequest {
        @ApiModelProperty("提供商")
        private String provider;

        @ApiModelProperty("API密钥")
        private String apiKey;

        @ApiModelProperty("API基础URL")
        private String baseUrl;

        @ApiModelProperty("模型名称")
        private String modelName;
    }
}
