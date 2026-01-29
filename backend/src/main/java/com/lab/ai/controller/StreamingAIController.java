package com.lab.ai.controller;

import com.lab.ai.dto.ApiResponse;
import com.lab.ai.dto.PaperData;
import com.lab.ai.dto.PaperExtractRequest;
import com.lab.ai.rag.EmbeddingService;
import com.lab.ai.rag.SupabaseVectorService;
import com.lab.ai.service.AIAnalysisPostProcessor;
import com.lab.ai.service.PaperAnalysisPromptBuilder;
import com.lab.ai.service.PaperAnalysisService;
import com.lab.service.TokenService;
import com.lab.ai.service.StreamingEmitterService;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * AI Streaming Controller
 * SSE for real-time AI analysis
 */
@Slf4j
@Api(tags = "AI Streaming")
@RestController
@RequestMapping("/ai/stream")
@RequiredArgsConstructor
public class StreamingAIController {

    private final StreamingChatLanguageModel streamingChatLanguageModel;
    private final StreamingEmitterService emitterService;
    private final PaperAnalysisService paperAnalysisService;
    private final PaperAnalysisPromptBuilder promptBuilder;
    private final AIAnalysisPostProcessor postProcessor;
    private final EmbeddingService embeddingService;
    private final SupabaseVectorService supabaseVectorService;
    private final TokenService tokenService;

    /**
     * Paper upload streaming endpoint
     * Shows real-time AI analysis progress during paper upload
     * pdf上传后自动解析，目前没有使用，未来待定
     */
    @ApiOperation("Paper upload with streaming analysis")
    @PostMapping(value = "/paper/upload", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter uploadPaperStream(@RequestParam("file") MultipartFile file) {
        SseEmitter emitter = emitterService.createEmitter(600000L);

        runAsyncWithErrorHandling(emitter, () -> {
            String fileName = file.getOriginalFilename();
            log.info("Starting paper upload streaming: {}", fileName);

            // Step 1: Upload file
            sendQuickStep(emitter, "upload_file", "Uploading PDF file...");

            // Step 2: Extract text from PDF
            emitterService.sendStepStart(emitter, "extract_text", "Extracting text from PDF...");
            PaperAnalysisService.PaperAnalysisResult analysis = paperAnalysisService.analyzePaper(file);

            // Send extracted information to frontend
            sendExtractedInfo(emitter, analysis);
            emitterService.sendStepComplete(emitter, "extract_text", "Text extracted successfully");

            // Step 3: AI Analyze paper content
            executeStreamingAnalysis(
                    emitter,
                    promptBuilder.buildForPdfUpload(analysis),
                    "analyze_paper",
                    "Paper analysis complete",
                    aiAnalysis -> postProcessor.processAndSave(emitter, PaperData.from(analysis), aiAnalysis)
            );
        });

        return emitter;
    }

    /**
     * Manual input paper analysis with streaming
     * 接收手动输入的论文信息（JSON），进行AI分析并保存到数据库
     */
    @ApiOperation("Manual input paper analysis with streaming")
    @PostMapping(value = "/paper/analyze", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter analyzePaperJson(@RequestBody PaperExtractRequest request) {
        SseEmitter emitter = emitterService.createEmitter(600000L);

        runAsyncWithErrorHandling(emitter, () -> {
            log.info("Starting paper analysis from manual input: {}", request.getTitle());

            // Step 1: Validate input
            emitterService.sendStepStart(emitter, "validate_input", "验证输入信息...");
            validatePaperRequest(request, emitter);
            emitterService.sendStepComplete(emitter, "validate_input", "输入验证通过");

            // Step 2: AI Analyze paper content
            executeStreamingAnalysis(
                    emitter,
                    promptBuilder.buildForManualInput(request),
                    "analyze_paper",
                    "AI 分析完成",
                    aiAnalysis -> postProcessor.processAndSave(emitter, PaperData.from(request), aiAnalysis)
            );
        });

        return emitter;
    }

    /**
     * 文件夹上传流式接口（必须指定关联的论文ID）
     */
    @ApiOperation("Code folder upload with streaming analysis")
    @PostMapping(value = "/folder/upload", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter uploadFolderStream(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam("paperId") Long paperId,
            @RequestHeader("Authorization") String authorization) {

        SseEmitter emitter = emitterService.createEmitter(600000L);

        runAsyncWithErrorHandling(emitter, () -> {
            log.info("开始文件夹上传: {} 个文件, 关联论文ID: {}", files.length, paperId);

            Long userId = extractUserId(authorization);

            // Step 1: 验证论文ID并加载论文信息
            SupabaseVectorService.PaperInfo paperInfo = loadAndValidatePaper(emitter, paperId);
            if (paperInfo == null) return;

            // Step 2 & 3: 一次遍历完成结构分析和代码收集
            FileAnalysisResult fileResult = analyzeAndCollectFiles(emitter, files);

            // Step 4: AI 分析代码
            executeCodeAnalysis(emitter, fileResult, paperInfo, paperId, userId);
        });

        return emitter;
    }

    /**
     * 获取所有论文列表（供前端选择器使用）
     */
    @ApiOperation("Get all papers for selection")
    @GetMapping("/papers/list")
    public Map<String, Object> getAllPapers() {
        return handleApiRequest(() -> {
            List<SupabaseVectorService.PaperInfo> papers = supabaseVectorService.getAllPapers();
            return ApiResponse.success(papers);
        });
    }

    /**
     * 根据ID获取论文详情
     */
    @ApiOperation("Get paper detail by ID")
    @GetMapping("/papers/{paperId}")
    public Map<String, Object> getPaperDetail(@PathVariable Long paperId) {
        return handleApiRequest(() -> {
            SupabaseVectorService.PaperInfo paper = supabaseVectorService.getPaperByLocalId(paperId);
            if (paper != null) {
                return ApiResponse.success(paper);
            }
            return ApiResponse.notFound("论文不存在");
        });
    }

    /**
     * 删除论文
     */
    @ApiOperation("Delete paper by ID")
    @DeleteMapping("/papers/{paperId}")
    public Map<String, Object> deletePaper(@PathVariable Long paperId) {
        return handleApiRequest(() -> {
            boolean deleted = supabaseVectorService.deletePaperByLocalId(paperId);
            if (deleted) {
                return ApiResponse.success("删除成功", null);
            }
            return ApiResponse.notFound("论文不存在");
        });
    }

    @ApiOperation("Health check")
    @GetMapping("/health")
    public String health() {
        return "SSE Streaming Service is ready";
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 统一的流式 AI 分析执行方法（合并 executeAnalysis 和 executeCodeAnalysis）
     */
    private void executeStreamingAnalysis(SseEmitter emitter, String prompt,
                                          String stepName, String completeMsg,
                                          Consumer<String> onCompleteCallback) {
        emitterService.sendStepStart(emitter, stepName, "AI 正在分析...");

        AtomicReference<String> aiAnalysis = new AtomicReference<>("");

        streamingChatLanguageModel.generate(
                List.of(UserMessage.from(prompt)),
                createStreamingHandler(emitter, stepName, completeMsg, aiAnalysis, onCompleteCallback)
        );
    }

    /**
     * 创建统一的 StreamingResponseHandler
     */
    private StreamingResponseHandler<AiMessage> createStreamingHandler(
            SseEmitter emitter, String stepName, String completeMsg,
            AtomicReference<String> aiAnalysis, Consumer<String> onCompleteCallback) {

        return new StreamingResponseHandler<AiMessage>() {
            @Override
            public void onNext(String token) {
                aiAnalysis.updateAndGet(v -> v + token);
                emitterService.sendContentChunk(emitter, token);
            }

            @Override
            public void onComplete(Response<AiMessage> response) {
                log.info("分析流式输出完成: {}", stepName);
                emitterService.sendStepComplete(emitter, stepName, completeMsg);
                onCompleteCallback.accept(aiAnalysis.get());
            }

            @Override
            public void onError(Throwable error) {
                log.error("分析流式输出失败: {}", stepName, error);
                emitterService.sendError(emitter, "分析失败: " + error.getMessage());
            }
        };
    }

    /**
     * 执行代码分析（使用统一的流式执行方法）
     */
    private void executeCodeAnalysis(SseEmitter emitter, FileAnalysisResult fileResult,
                                     SupabaseVectorService.PaperInfo paperInfo,
                                     Long paperId, Long userId) {
        String analysisPrompt = promptBuilder.buildForCodeAnalysis(
                fileResult.allCode(), fileResult.fileList(), paperInfo);
        log.info("发送 Prompt 到 LLM，长度: {} 字符", analysisPrompt.length());

        executeStreamingAnalysis(
                emitter,
                analysisPrompt,
                "analyze_code",
                "分析完毕",
                aiAnalysis -> {
                    // 返回结果
                    Map<String, Object> data = Map.of(
                            "paperId", paperId,
                            "paperTitle", paperInfo.getTitle(),
                            "fileCount", fileResult.pythonFiles().size(),
                            "files", fileResult.pythonFiles(),
                            "aiAnalysis", aiAnalysis
                    );
                    emitterService.sendDone(emitter, data);

                    // 保存代码分析结果到数据库
                    saveCodeAnalysisResult(userId, paperInfo, paperId, fileResult.pythonFiles().size(), aiAnalysis);
                }
        );
    }

    /**
     * 合并文件结构分析和代码收集（一次遍历完成）
     */
    private FileAnalysisResult analyzeAndCollectFiles(SseEmitter emitter, MultipartFile[] files) {
        // Step 1: 分析文件结构
        emitterService.sendStepStart(emitter, "analyze_structure", "分析文件夹结构...");

        List<Map<String, String>> pythonFiles = new ArrayList<>();
        StringBuilder allCode = new StringBuilder();
        List<Map<String, String>> fileList = new ArrayList<>();

        for (MultipartFile file : files) {
            String fileName = file.getOriginalFilename();
            if (fileName != null && fileName.endsWith(".py")) {
                // 添加到结构列表
                pythonFiles.add(Map.of(
                        "name", fileName,
                        "path", fileName,
                        "size", String.valueOf(file.getSize())
                ));

                // 收集代码内容
                try {
                    String code = new String(file.getBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    String truncatedCode = code.length() > 3000 ? code.substring(0, 3000) : code;

                    allCode.append("\n\n==== 文件: ").append(fileName).append(" ====\n");
                    allCode.append(truncatedCode);

                    fileList.add(Map.of(
                            "name", fileName,
                            "size", String.valueOf(code.length())
                    ));
                } catch (Exception e) {
                    log.warn("读取文件失败: {}", fileName, e);
                }
            }
        }

        emitterService.sendStepMessage(emitter, "找到 " + pythonFiles.size() + " 个 Python 文件");
        emitterService.sendStepComplete(emitter, "analyze_structure", "结构分析完毕");

        // Step 2: 收集代码（已完成，只发送消息）
        emitterService.sendStepStart(emitter, "collect_code", "收集所有代码文件...");
        emitterService.sendStepMessage(emitter, "已收集 " + fileList.size() + " 个文件，总计 " + (allCode.length() / 1000) + "KB");
        emitterService.sendStepComplete(emitter, "collect_code", "代码收集完毕");

        return new FileAnalysisResult(pythonFiles, allCode.toString(), fileList);
    }

    /**
     * 文件分析结果（合并结构分析和代码收集的结果）
     */
    private record FileAnalysisResult(
            List<Map<String, String>> pythonFiles,
            String allCode,
            List<Map<String, String>> fileList
    ) {}

    /**
     * 统一的异步任务执行与异常处理
     */
    private void runAsyncWithErrorHandling(SseEmitter emitter, Runnable task) {
        CompletableFuture.runAsync(() -> {
            try {
                task.run();
            } catch (Exception e) {
                log.error("异步任务执行失败", e);
                emitterService.sendError(emitter, "处理失败: " + e.getMessage());
            }
        });
    }

    /**
     * 统一的 API 请求处理（含异常处理）
     */
    private Map<String, Object> handleApiRequest(java.util.function.Supplier<ApiResponse<Object>> request) {
        try {
            return request.get().toMap();
        } catch (Exception e) {
            log.error("API 请求处理失败", e);
            return ApiResponse.serverError("处理失败: " + e.getMessage()).toMap();
        }
    }

    /**
     * 验证论文请求
     */
    private void validatePaperRequest(PaperExtractRequest request, SseEmitter emitter) {
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            emitterService.sendError(emitter, "论文标题不能为空");
            throw new IllegalArgumentException("标题不能为空");
        }
        if (request.getAbstractText() == null || request.getAbstractText().trim().isEmpty()) {
            emitterService.sendError(emitter, "摘要不能为空");
            throw new IllegalArgumentException("摘要不能为空");
        }
    }

    /**
     * 加载并验证论文信息
     */
    private SupabaseVectorService.PaperInfo loadAndValidatePaper(SseEmitter emitter, Long paperId) {
        emitterService.sendStepStart(emitter, "load_paper", "加载论文信息...");
        SupabaseVectorService.PaperInfo paperInfo = supabaseVectorService.getPaperByLocalId(paperId);
        if (paperInfo == null) {
            emitterService.sendError(emitter, "未找到指定的论文，请先上传该论文");
            return null;
        }
        emitterService.sendStepMessage(emitter, "已关联论文: " + paperInfo.getTitle());
        emitterService.sendStepComplete(emitter, "load_paper", "论文信息加载完毕");
        return paperInfo;
    }

    /**
     * 发送提取的论文信息
     */
    private void sendExtractedInfo(SseEmitter emitter, PaperAnalysisService.PaperAnalysisResult analysis) {
        String title = analysis.getTitle() != null ? analysis.getTitle() : "Unknown";
        String abstractText = analysis.getAbstractText() != null ? analysis.getAbstractText() : "";
        String methodName = analysis.getMethodName() != null ? analysis.getMethodName() : "Unknown";

        emitterService.sendStepMessage(emitter, "Title: " + title);
        if (abstractText.length() > 20) {
            String shortAbstract = abstractText.length() > 150
                    ? abstractText.substring(0, 150) + "..."
                    : abstractText;
            emitterService.sendStepMessage(emitter, "Abstract: " + shortAbstract);
        }
        emitterService.sendStepMessage(emitter, "Method: " + methodName);
    }

    /**
     * 保存代码分析结果
     */
    private void saveCodeAnalysisResult(Long userId, SupabaseVectorService.PaperInfo paperInfo,
                                        Long paperId, int fileCount, String analysisResult) {
        if (userId == null) return;

        try {
            float[] embedding = embeddingService.embed(analysisResult);
            String description = "代码分析 - " + paperInfo.getTitle() + " (" + fileCount + " 个文件)";
            String codeText = analysisResult + "\n\n关联论文: " + paperInfo.getTitle();
            supabaseVectorService.saveCoreCode(userId, description, codeText, embedding, paperId);
            log.info("代码分析结果已保存: userId={}, paperId={}", userId, paperId);
        } catch (Exception e) {
            log.error("保存代码分析结果失败: userId={}, paperId={}", userId, paperId, e);
        }
    }

    /**
     * 提取用户ID
     */
    private Long extractUserId(String authorization) {
        try {
            String token = authorization.replace("Bearer ", "");
            return tokenService.getUserIdFromToken(token);
        } catch (Exception e) {
            log.warn("无法获取用户ID: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 快速发送步骤完成（progress + complete）
     */
    private void sendQuickStep(SseEmitter emitter, String stepId, String message) {
        emitterService.sendStepStart(emitter, stepId, message);
        emitterService.sendStepProgress(emitter, stepId, 100);
        emitterService.sendStepComplete(emitter, stepId, "File uploaded");
    }
}
