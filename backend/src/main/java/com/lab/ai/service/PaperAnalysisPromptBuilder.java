package com.lab.ai.service;

import com.lab.ai.dto.PaperExtractRequest;
import com.lab.ai.rag.SupabaseVectorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 论文分析 Prompt 构建器
 * 统一管理所有 AI 分析提示词的构建逻辑
 */
@Component
@RequiredArgsConstructor
public class PaperAnalysisPromptBuilder {

    private static final int MAX_ABSTRACT_LENGTH = 3000;
    private static final int MAX_CODE_LENGTH = 20000;
    private static final int MAX_STRING_LENGTH = 5000;

    /**
     * 构建 PDF 上传后的论文分析 Prompt
     */
    public String buildForPdfUpload(PaperAnalysisService.PaperAnalysisResult analysis) {
        return String.format("""
                你是一位论文分析专家。请从以下论文内容中提取方法的核心架构描述。

                [论文标题]
                %s

                [摘要]
                %s

                请输出以下内容（使用中文）：

                ## 方法名称
                [简洁的方法名称，如"ResNet"、"Vision Transformer"、"MobileNet"等]

                ## 方法类别
                [选择一个：CNN架构、注意力机制、轻量化模型、Transformer、检测网络、分割网络、生成模型等]

                ## 核心方法描述
                [详细描述该方法的核心思想，要求包含：
                1. 整体架构设计（如网络层数、主要模块组成）
                2. 关键技术点（如特殊的卷积方式、注意力机制、残差连接等）
                3. 模块之间的连接方式
                4. 与传统方法的区别

                要求：5-10句话，尽可能详细，这将用于后续代码分析的参考依据]
                """,
                analysis.getTitle(),
                truncate(analysis.getAbstractText(), MAX_ABSTRACT_LENGTH));
    }

    /**
     * 构建手动输入的论文分析 Prompt
     */
    public String buildForManualInput(PaperExtractRequest request) {
        return String.format("""
                你是一位论文分析专家。请从以下论文内容中提取方法的核心架构描述。

                [论文标题]
                %s

                [摘要]
                %s

                [方法描述]
                %s

                请输出以下内容（使用中文）：

                ## 方法名称
                [简洁的方法名称，如"ResNet"、"Vision Transformer"、"MobileNet"等]

                ## 方法类别
                [选择一个：CNN架构、注意力机制、轻量化模型、Transformer、检测网络、分割网络、生成模型等]

                ## 核心方法描述
                [详细描述该方法的核心思想，要求包含：
                1. 整体架构设计（如网络层数、主要模块组成）
                2. 关键技术点（如特殊的卷积方式、注意力机制、残差连接等）
                3. 模块之间的连接方式

                要求：5-10句话，尽可能详细，这将用于后续代码分析的参考依据]
                """,
                safeString(request.getTitle()),
                safeString(request.getAbstractText()),
                safeString(request.getMethodDescription()));
    }

    /**
     * 构建多文件代码分析 Prompt（包含论文上下文）
     */
    public String buildForCodeAnalysis(String allCode, List<Map<String, String>> fileList, SupabaseVectorService.PaperInfo paperInfo) {
        String paperContext = buildPaperContext(paperInfo);
        String fileListStr = buildFileListString(fileList);

        return String.format("""
                你是一位深度学习代码分析专家。用户上传了实现某篇论文的代码文件夹。

                %s

                ## 代码文件列表
                %s

                ## 所有代码内容
                %s

                ## 任务
                根据参考论文的核心方法描述，从代码中找出对应的实现，并输出完整代码块。

                ## 输出格式

                ### 一、核心模块代码
                [找到与论文方法描述对应的关键模块实现，输出完整代码块]

                ### 二、训练代码
                [输出训练相关的完整代码：
                - 训练主循环
                - 损失函数
                - 优化器
                - 学习率调度器等]

                ## 要求
                - 代码块必须完整
                - 用中文标注代码对应的论文方法部分
                - 不要输出数据加载、工具函数等辅助代码
                """,
                paperContext,
                fileListStr,
                truncate(allCode, MAX_CODE_LENGTH) + (allCode.length() > MAX_CODE_LENGTH ? "\n... (代码已截断)" : ""));
    }

    /**
     * 构建论文上下文字符串
     */
    private String buildPaperContext(SupabaseVectorService.PaperInfo paperInfo) {
        return String.format("""
                ## 参考论文信息
                【论文标题】%s
                【方法名称】%s

                【核心方法描述】
                %s
                """,
                paperInfo.getTitle(),
                paperInfo.getMethodName(),
                paperInfo.getMethodDescription());
    }

    /**
     * 构建文件列表字符串
     */
    private String buildFileListString(List<Map<String, String>> fileList) {
        StringBuilder sb = new StringBuilder();
        for (Map<String, String> file : fileList) {
            sb.append("- ").append(file.get("name")).append("\n");
        }
        return sb.toString();
    }

    /**
     * 截断文本到指定长度
     */
    public static String truncate(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }

    /**
     * 安全处理字符串，防止空值和过长
     */
    public static String safeString(String s) {
        if (s == null || s.trim().isEmpty()) return "未提供";
        if (s.length() > MAX_STRING_LENGTH) return s.substring(0, MAX_STRING_LENGTH) + "...";
        return s;
    }
}
