package com.lab.ai.controller;

import com.lab.ai.dto.PaperExtractRequest;
import com.lab.ai.dto.PaperExtractResponse;
import com.lab.ai.service.StreamingEmitterService;
import com.lab.ai.rag.EmbeddingService;
import com.lab.ai.rag.SupabaseVectorService;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.StreamingResponseHandler;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;

/**
 * Paper Controller
 * Manual input -> AI Analysis -> Save to Database
 */
@Slf4j
@Api(tags = "Paper Management")
@RestController
@RequestMapping("/ai/papers")
@RequiredArgsConstructor
public class PaperController {

    private final StreamingChatLanguageModel streamingChatLanguageModel;
    private final StreamingEmitterService emitterService;
    private final EmbeddingService embeddingService;
    private final SupabaseVectorService supabaseVectorService;

    /**
     * AI Analysis with true streaming (only analysis, no database save)
     */
    @ApiOperation("AI analyze paper (streaming)")
    @PostMapping(value = "/analyze", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter analyzePaperStream(@RequestBody PaperExtractRequest request) {
        SseEmitter emitter = emitterService.createEmitter(300000L); // 5 minutes

        CompletableFuture.runAsync(() -> {
            try {
                log.info("Starting AI analysis for paper: {}", request.getTitle());

                // Analyze with AI
                emitterService.sendStepStart(emitter, "ai_analysis", "AI 正在分析论文内容...");

                String analysisPrompt = buildAnalysisPrompt(request);
                StringBuilder aiAnalysis = new StringBuilder();

                // Use true streaming
                streamingChatLanguageModel.generate(
                    List.of(UserMessage.from(analysisPrompt)),
                    new StreamingResponseHandler<AiMessage>() {
                        @Override
                        public void onNext(String token) {
                            aiAnalysis.append(token);
                            emitterService.sendContentChunk(emitter, token);
                        }

                        @Override
                        public void onComplete(Response<AiMessage> response) {
                            emitterService.sendStepComplete(emitter, "ai_analysis", "AI 分析完成");

                            // Send completion - don't save to database yet
                            Map<String, Object> data = new HashMap<>();
                            data.put("aiAnalysis", aiAnalysis.toString());
                            emitterService.sendDone(emitter, data);

                            log.info("Paper analysis complete: {}", request.getTitle());
                        }

                        @Override
                        public void onError(Throwable error) {
                            log.error("Paper analysis failed", error);
                            emitterService.sendError(emitter, "分析失败: " + error.getMessage());
                        }
                    }
                );

            } catch (Exception e) {
                log.error("Paper analysis setup failed", e);
                emitterService.sendError(emitter, "分析失败: " + e.getMessage());
            }
        });

        return emitter;
    }

    /**
     * Save paper to database
     */
    @ApiOperation("Save paper to database")
    @PostMapping("/save")
    public Map<String, Object> savePaper(@RequestBody Map<String, Object> requestData) {
        try {
            log.info("Saving paper to database: {}", requestData.get("title"));

            // Get AI analysis
            String aiAnalysis = (String) requestData.get("aiAnalysis");

            // First generate embeddings
            float[] embedding = embeddingService.embedPaper(
                (String) requestData.get("title"),
                (String) requestData.get("abstractText"),
                (String) requestData.get("methodDescription"),
                ""
            );

            // Then save to vector database with AI analysis
            Long localId = System.currentTimeMillis();
            Long supabaseId = supabaseVectorService.savePaper(
                localId,
                (String) requestData.get("title"),
                (String) requestData.get("abstractText"),
                "",
                (String) requestData.get("venue"),
                requestData.get("year") != null ? Integer.valueOf(requestData.get("year").toString()) : 0,
                "",
                (String) requestData.get("methodDescription"),
                "",
                "",
                aiAnalysis,  // Save AI analysis
                embedding
            );

            Map<String, Object> result = new HashMap<>();
            result.put("code", 200);
            result.put("msg", "保存成功");
            result.put("paperId", localId);
            return result;

        } catch (Exception e) {
            log.error("Save paper failed", e);
            Map<String, Object> result = new HashMap<>();
            result.put("code", 500);
            result.put("msg", "保存失败: " + e.getMessage());
            return result;
        }
    }

    private String buildAnalysisPrompt(PaperExtractRequest request) {
        return String.format("""
                你是一个专业的学术论文分析助手。请分析以下论文内容。

                【论文标题】
                %s

                【摘要】
                %s

                【方法描述】
                %s

                【发表信息】
                会议/期刊: %s, 年份: %s

                请以对话的方式分析这篇论文，包括：
                1. 论文的主要贡献是什么？
                2. 提出了什么方法或模型？
                3. 有哪些关键创新点？
                4. 这个方法有什么优势和局限性？

                请用自然语言回答，不要使用 JSON 格式，模仿一个智能助手在给研究者讲解这篇论文。
                """,
                safeString(request.getTitle()),
                safeString(request.getAbstractText()),
                safeString(request.getMethodDescription()),
                safeString(request.getVenue()),
                request.getYear()
        );
    }

    private String safeString(String s) {
        if (s == null || s.isEmpty()) return "未提供";
        if (s.length() > 3000) return s.substring(0, 3000) + "...";
        return s;
    }
}
