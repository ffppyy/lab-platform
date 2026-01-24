package com.lab.ai.dto;

import com.lab.ai.service.PaperAnalysisService;
import com.lab.ai.service.PaperRetrievalService;
import lombok.Data;

import java.util.List;

/**
 * 论文上传响应DTO
 */
@Data
public class PaperUploadResponse {
    /**
     * 论文ID
     */
    private Long id;

    /**
     * 论文标题
     */
    private String title;

    /**
     * 方法名称
     */
    private String methodName;

    /**
     * 方法类别
     */
    private String methodCategory;

    /**
     * 方法描述
     */
    private String methodDescription;

    /**
     * 关键创新点
     */
    private String keyInnovations;

    /**
     * PDF存储路径
     */
    private String pdfPath;

    /**
     * 创建成功
     */
    private Boolean success;

    /**
     * 错误信息
     */
    private String error;

    public static PaperUploadResponse success(PaperAnalysisService.PaperAnalysisResult analysis, Long id) {
        PaperUploadResponse response = new PaperUploadResponse();
        response.setId(id);
        response.setTitle(analysis.getTitle());
        response.setMethodName(analysis.getMethodName());
        response.setMethodCategory(analysis.getMethodCategory());
        response.setMethodDescription(analysis.getMethodDescription());
        response.setKeyInnovations(analysis.getKeyInnovations());
        response.setPdfPath(analysis.getPdfPath());
        response.setSuccess(true);
        return response;
    }

    public static PaperUploadResponse failure(String error) {
        PaperUploadResponse response = new PaperUploadResponse();
        response.setSuccess(false);
        response.setError(error);
        return response;
    }
}
