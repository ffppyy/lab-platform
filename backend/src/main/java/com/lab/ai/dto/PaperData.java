package com.lab.ai.dto;

import com.lab.ai.service.PaperAnalysisService;
import lombok.Data;

/**
 * 统一的论文数据载体
 * 用于从不同来源（PDF解析、手动输入）的论文数据统一处理
 */
@Data
public class PaperData {
    private String title;
    private String abstractText;
    private String authors;
    private String venue;
    private Integer year;
    private String methodName;
    private String methodDescription;

    /**
     * 从 PaperExtractRequest 创建
     */
    public static PaperData from(PaperExtractRequest request) {
        PaperData data = new PaperData();
        data.setTitle(request.getTitle());
        data.setAbstractText(request.getAbstractText());
        data.setVenue(request.getVenue());
        data.setYear(request.getYear());
        data.setMethodDescription(request.getMethodDescription());
        return data;
    }

    /**
     * 从 PaperAnalysisResult 创建
     */
    public static PaperData from(PaperAnalysisService.PaperAnalysisResult result) {
        PaperData data = new PaperData();
        data.setTitle(result.getTitle());
        data.setAbstractText(result.getAbstractText());
        data.setAuthors(result.getAuthors());
        data.setVenue(result.getVenue());
        data.setYear(result.getYear());
        data.setMethodName(result.getMethodName());
        data.setMethodDescription(result.getMethodDescription());
        return data;
    }

    /**
     * 获取标题，如果为空返回默认值
     */
    public String getTitleOrDefault(String defaultValue) {
        return title != null && !title.trim().isEmpty() ? title : defaultValue;
    }

    /**
     * 获取摘要，如果为空返回默认值
     */
    public String getAbstractOrDefault(String defaultValue) {
        return abstractText != null && !abstractText.trim().isEmpty() ? abstractText : defaultValue;
    }

    /**
     * 获取年份，如果为空返回默认值
     */
    public int getYearOrDefault(int defaultValue) {
        return year != null ? year : defaultValue;
    }
}
