package com.lab.ai.service;

import com.lab.ai.dto.PaperData;
import com.lab.ai.rag.EmbeddingService;
import com.lab.ai.rag.SupabaseVectorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI 分析后处理器
 * 统一处理 AI 分析完成后的解析、向量生成、数据库保存等逻辑
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AIAnalysisPostProcessor {

    private final StreamingEmitterService emitterService;
    private final EmbeddingService embeddingService;
    private final SupabaseVectorService supabaseVectorService;

    /**
     * 论文结构化信息
     */
    @lombok.Data
    public static class PaperStructuredInfo {
        private String methodName;
        private String methodCategory;
        private String methodDescription;
    }

    /**
     * 统一的后处理流程（合并 continueAfterJsonAnalysis 和 continueAfterAnalysis）
     *
     * @param emitter    SSE 发射器
     * @param paperData  论文数据（统一来源）
     * @param aiAnalysis AI 分析结果
     */
    public void processAndSave(SseEmitter emitter, PaperData paperData, String aiAnalysis) {
        try {
            // Step 1: 解析 AI 输出的结构化信息
            emitterService.sendStepStart(emitter, "parse_analysis", "解析AI分析结果...");
            PaperStructuredInfo info = parsePaperAnalysis(aiAnalysis);
            emitterService.sendStepMessage(emitter, "方法名称: " + getDefault(info.getMethodName(), "未识别"));
            emitterService.sendStepMessage(emitter, "方法类别: " + getDefault(info.getMethodCategory(), "未识别"));
            emitterService.sendStepComplete(emitter, "parse_analysis", "解析完毕");

            // Step 2: 生成向量
            emitterService.sendStepStart(emitter, "generate_embeddings", "生成向量中...");
            float[] embedding = embeddingService.embedPaper(
                    paperData.getTitle(),
                    paperData.getAbstractText(),
                    info.getMethodDescription(),
                    null  // 创新点不再使用
            );
            emitterService.sendStepComplete(emitter, "generate_embeddings", "向量生成完毕");

            // Step 3: 保存到数据库
            emitterService.sendStepStart(emitter, "save_database", "保存到数据库...");
            Long localId = System.currentTimeMillis();
            supabaseVectorService.savePaper(
                    localId,
                    paperData.getTitle(),
                    paperData.getAbstractText(),
                    paperData.getAuthors(),
                    paperData.getVenue(),
                    paperData.getYearOrDefault(0),
                    info.getMethodName(),
                    info.getMethodDescription(),
                    info.getMethodCategory(),
                    null,  // 创新点不再使用
                    aiAnalysis,
                    embedding
            );
            emitterService.sendStepComplete(emitter, "save_database", "保存成功");

            // Step 4: 返回结果
            Map<String, Object> data = new HashMap<>();
            data.put("paperId", localId);
            data.put("title", paperData.getTitleOrDefault(""));
            data.put("methodName", info.getMethodName());
            data.put("methodCategory", info.getMethodCategory());
            data.put("methodDescription", info.getMethodDescription());
            data.put("aiAnalysis", aiAnalysis);
            emitterService.sendDone(emitter, data);

            log.info("论文分析后处理完成: {}, localId={}", paperData.getTitle(), localId);

        } catch (Exception e) {
            log.error("论文分析后处理失败", e);
            emitterService.sendError(emitter, "处理失败: " + e.getMessage());
        }
    }

    /**
     * 解析 AI 输出的结构化论文信息
     */
    public PaperStructuredInfo parsePaperAnalysis(String aiAnalysis) {
        PaperStructuredInfo info = new PaperStructuredInfo();
        info.setMethodName(extractSection(aiAnalysis, "方法名称"));
        info.setMethodCategory(extractSection(aiAnalysis, "方法类别"));
        info.setMethodDescription(extractSection(aiAnalysis, "核心方法描述"));
        return info;
    }

    /**
     * 从 AI 分析结果中提取指定章节内容
     */
    private String extractSection(String text, String sectionName) {
        try {
            String pattern = sectionName + "\\s*\\n([^#]+?)(?=\\n##|$)";
            Pattern p = Pattern.compile(pattern, Pattern.DOTALL);
            Matcher m = p.matcher(text);
            if (m.find()) {
                String result = m.group(1).trim();
                result = result.replaceAll("\\[.*?\\]", "").trim();
                return result;
            }
        } catch (Exception e) {
            log.warn("提取章节失败: {}", sectionName, e);
        }
        return "";
    }

    /**
     * 获取默认值
     */
    private String getDefault(String value, String defaultValue) {
        return (value != null && !value.isEmpty()) ? value : defaultValue;
    }
}
