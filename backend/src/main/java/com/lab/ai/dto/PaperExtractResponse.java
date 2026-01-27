package com.lab.ai.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 论文提取响应
 */
@Data
@ApiModel("论文提取响应")
public class PaperExtractResponse {

    @ApiModelProperty("状态码")
    private Integer code;

    @ApiModelProperty("消息")
    private String msg;

    @ApiModelProperty("数据")
    private PaperData data;

    @Data
    public static class PaperData {
        @ApiModelProperty("论文标题")
        private String title;

        @ApiModelProperty("摘要")
        private String abstractText;

        @ApiModelProperty("方法描述")
        private String methodDescription;

        @ApiModelProperty("会议/期刊")
        private String venue;

        @ApiModelProperty("年份")
        private Integer year;
    }
}
