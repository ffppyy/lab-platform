package com.lab.ai.controller;

import com.lab.ai.dto.CodeImproveRequest;
import com.lab.ai.dto.CodeImproveResult;
import com.lab.ai.dto.PaperExtractRequest;
import com.lab.ai.dto.PaperUploadResponse;
import com.lab.ai.service.CodeImproveService;
import com.lab.ai.service.PaperAnalysisService;
import com.lab.ai.service.StreamingEmitterService;
import com.lab.ai.rag.EmbeddingService;
import com.lab.ai.rag.SupabaseVectorService;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.StreamingResponseHandler;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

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

    private final ChatLanguageModel chatLanguageModel;
    private final StreamingChatLanguageModel streamingChatLanguageModel;
    private final StreamingEmitterService emitterService;
    private final CodeImproveService codeImproveService;
    private final PaperAnalysisService paperAnalysisService;
    private final EmbeddingService embeddingService;
    private final SupabaseVectorService supabaseVectorService;

    /**
     * Code improvement streaming endpoint
     */
    @ApiOperation("Code improvement (streaming)")
    @PostMapping(value = "/code/improve", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter improveCodeStream(@RequestBody CodeImproveRequest request) {
        SseEmitter emitter = emitterService.createEmitter();

        CompletableFuture.runAsync(() -> {
            try {
                // Step 1: Analyze user code
                emitterService.sendStepStart(emitter, "analyze_code", "Analyzing code...");

                String analysisPrompt = buildCodeAnalysisPrompt(request);

                // Use TRUE streaming API with StreamingResponseHandler
                AtomicReference<String> analysisResult = new AtomicReference<>("");

                streamingChatLanguageModel.generate(
                    List.of(UserMessage.from(analysisPrompt)),
                    new StreamingResponseHandler<AiMessage>() {
                        @Override
                        public void onNext(String token) {
                            analysisResult.updateAndGet(v -> v + token);
                            emitterService.sendContentChunk(emitter, token);
                        }

                        @Override
                        public void onComplete(Response<AiMessage> response) {
                            log.info("Code analysis streaming complete");
                            emitterService.sendStepComplete(emitter, "analyze_code", "Analysis complete");

                            emitterService.sendStepStart(emitter, "search_papers", "Searching papers...");
                            try {
                                Thread.sleep(500);
                                emitterService.sendStepProgress(emitter, "search_papers", 50);
                                Thread.sleep(500);
                                emitterService.sendStepComplete(emitter, "search_papers", "Papers found");
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                            }

                            emitterService.sendStepStart(emitter, "generate_code", "Generating improvements...");
                            emitterService.sendStepProgress(emitter, "generate_code", 30);

                            try {
                                CodeImproveResult result = codeImproveService.improveCode(request);
                                emitterService.sendStepProgress(emitter, "generate_code", 100);
                                emitterService.sendStepComplete(emitter, "generate_code", "Generation complete");

                                Map<String, Object> data = Map.of(
                                    "result", result,
                                    "analysis", analysisResult.get()
                                );
                                emitterService.sendDone(emitter, data);
                            } catch (Exception e) {
                                log.error("Code generation failed", e);
                                emitterService.sendError(emitter, "Generation failed: " + e.getMessage());
                            }
                        }

                        @Override
                        public void onError(Throwable error) {
                            log.error("Code analysis streaming failed", error);
                            emitterService.sendError(emitter, "Analysis failed: " + error.getMessage());
                        }
                    }
                );

                return;

            } catch (Exception e) {
                log.error("Streaming failed", e);
                emitterService.sendError(emitter, e.getMessage());
            }
        });

        return emitter;
    }

    /**
     * Paper upload streaming endpoint
     * Shows real-time AI analysis progress during paper upload
     */
    @ApiOperation("Paper upload with streaming analysis")
    @PostMapping(value = "/paper/upload", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter uploadPaperStream(@RequestParam("file") MultipartFile file) {
        SseEmitter emitter = emitterService.createEmitter(600000L); // 10 minutes for paper upload

        CompletableFuture.runAsync(() -> {
            try {
                String fileName = file.getOriginalFilename();
                log.info("Starting paper upload streaming: {}", fileName);

                // Step 1: Upload file
                emitterService.sendStepStart(emitter, "upload_file", "Uploading PDF file...");
                emitterService.sendStepProgress(emitter, "upload_file", 100);
                emitterService.sendStepComplete(emitter, "upload_file", "File uploaded");

                // Step 2: Extract text from PDF
                emitterService.sendStepStart(emitter, "extract_text", "Extracting text from PDF...");
                PaperAnalysisService.PaperAnalysisResult analysis = paperAnalysisService.analyzePaper(file);

                // Send extracted information to frontend
                String title = analysis.getTitle() != null ? analysis.getTitle() : "Unknown";
                String abstractText = analysis.getAbstractText() != null ? analysis.getAbstractText() : "";
                String methodName = analysis.getMethodName() != null ? analysis.getMethodName() : "Unknown";

                emitterService.sendStepMessage(emitter, "Title: " + title);
                if (abstractText != null && !abstractText.isEmpty() && abstractText.length() > 20) {
                    String shortAbstract = abstractText.length() > 150 ? abstractText.substring(0, 150) + "..." : abstractText;
                    emitterService.sendStepMessage(emitter, "Abstract: " + shortAbstract);
                }
                emitterService.sendStepMessage(emitter, "Method: " + methodName);
                emitterService.sendStepProgress(emitter, "extract_text", 100);
                emitterService.sendStepComplete(emitter, "extract_text", "Text extracted successfully");

                // Step 3: AI Analyze paper content
                emitterService.sendStepStart(emitter, "analyze_paper", "AI is analyzing paper content...");

                String analysisPrompt = buildPaperAnalysisPrompt(analysis);
                AtomicReference<String> aiAnalysis = new AtomicReference<>("");

                streamingChatLanguageModel.generate(
                    List.of(UserMessage.from(analysisPrompt)),
                    new StreamingResponseHandler<AiMessage>() {
                        @Override
                        public void onNext(String token) {
                            aiAnalysis.updateAndGet(v -> v + token);
                            emitterService.sendContentChunk(emitter, token);
                        }

                        @Override
                        public void onComplete(Response<AiMessage> response) {
                            log.info("Paper analysis streaming complete");
                            emitterService.sendStepComplete(emitter, "analyze_paper", "Paper analysis complete");
                            continueAfterAnalysis(emitter, analysis, aiAnalysis.get());
                        }

                        @Override
                        public void onError(Throwable error) {
                            log.error("Paper analysis streaming failed", error);
                            emitterService.sendError(emitter, "Analysis failed: " + error.getMessage());
                        }
                    }
                );

                return;



            } catch (Exception e) {
                log.error("Paper upload streaming failed", e);
                emitterService.sendError(emitter, "Upload failed: " + e.getMessage());
            }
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

        CompletableFuture.runAsync(() -> {
            try {
                log.info("Starting paper analysis from manual input: {}", request.getTitle());

                // Step 1: Validate input
                emitterService.sendStepStart(emitter, "validate_input", "验证输入信息...");
                if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
                    emitterService.sendError(emitter, "论文标题不能为空");
                    return;
                }
                if (request.getAbstractText() == null || request.getAbstractText().trim().isEmpty()) {
                    emitterService.sendError(emitter, "摘要不能为空");
                    return;
                }
                emitterService.sendStepComplete(emitter, "validate_input", "输入验证通过");

                // Step 2: AI Analyze paper content
                emitterService.sendStepStart(emitter, "analyze_paper", "AI 正在分析论文内容...");

                // Build prompt for analysis
                String analysisPrompt = String.format("""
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
                        4. 与传统方法的区别

                        要求：5-10句话，尽可能详细，这将用于后续代码分析的参考依据]
                        """,
                        safeString(request.getTitle()),
                        safeString(request.getAbstractText()),
                        safeString(request.getMethodDescription()));

                AtomicReference<String> aiAnalysis = new AtomicReference<>("");

                streamingChatLanguageModel.generate(
                    List.of(UserMessage.from(analysisPrompt)),
                    new StreamingResponseHandler<AiMessage>() {
                        @Override
                        public void onNext(String token) {
                            aiAnalysis.updateAndGet(v -> v + token);
                            emitterService.sendContentChunk(emitter, token);
                        }

                        @Override
                        public void onComplete(Response<AiMessage> response) {
                            log.info("Paper analysis streaming complete");
                            emitterService.sendStepComplete(emitter, "analyze_paper", "AI 分析完成");
                            // Continue with parsing and saving
                            continueAfterJsonAnalysis(emitter, request, aiAnalysis.get());
                        }

                        @Override
                        public void onError(Throwable error) {
                            log.error("Paper analysis streaming failed", error);
                            emitterService.sendError(emitter, "Analysis failed: " + error.getMessage());
                        }
                    }
                );

                return;

            } catch (Exception e) {
                log.error("Paper analysis from JSON failed", e);
                emitterService.sendError(emitter, "Analysis failed: " + e.getMessage());
            }
        });

        return emitter;
    }

    /**
     * Continue processing after AI analysis is complete (for manual input)
     * 解析AI输出并保存到数据库
     */
    private void continueAfterJsonAnalysis(SseEmitter emitter, PaperExtractRequest request, String aiAnalysis) {
        try {
            // 解析AI输出的结构化信息
            emitterService.sendStepStart(emitter, "parse_analysis", "解析AI分析结果...");
            PaperStructuredInfo info = parsePaperAnalysis(aiAnalysis);
            emitterService.sendStepMessage(emitter, "方法名称: " + (info.getMethodName() != null ? info.getMethodName() : "未识别"));
            emitterService.sendStepMessage(emitter, "方法类别: " + (info.getMethodCategory() != null ? info.getMethodCategory() : "未识别"));
            emitterService.sendStepComplete(emitter, "parse_analysis", "解析完毕");

            // 生成向量（使用解析后的方法描述）
            emitterService.sendStepStart(emitter, "generate_embeddings", "生成向量中...");
            float[] embedding = embeddingService.embedPaper(
                request.getTitle(),
                request.getAbstractText(),
                info.getMethodDescription(),  // 使用AI解析的方法描述
                null  // 创新点不再使用
            );
            emitterService.sendStepComplete(emitter, "generate_embeddings", "向量生成完毕");

            // 保存到数据库（使用解析后的结构化信息）
            emitterService.sendStepStart(emitter, "save_database", "保存到数据库...");
            Long localId = System.currentTimeMillis();
            Long supabaseId = supabaseVectorService.savePaper(
                localId,
                request.getTitle(),
                request.getAbstractText(),
                null,  // authors
                request.getVenue(),
                request.getYear() != null ? request.getYear() : 0,
                info.getMethodName(),        // 解析后的方法名称
                info.getMethodDescription(), // 解析后的方法描述
                info.getMethodCategory(),    // 解析后的方法类别
                null,                         // 创新点不再使用
                aiAnalysis,
                embedding
            );
            emitterService.sendStepComplete(emitter, "save_database", "保存成功");

            // 返回结果
            Map<String, Object> data = new java.util.HashMap<>();
            data.put("paperId", localId);
            data.put("title", request.getTitle());
            data.put("methodName", info.getMethodName());
            data.put("methodCategory", info.getMethodCategory());
            data.put("methodDescription", info.getMethodDescription());
            data.put("aiAnalysis", aiAnalysis);
            emitterService.sendDone(emitter, data);

            log.info("Paper analysis complete: {}, localId={}", request.getTitle(), localId);

        } catch (Exception e) {
            log.error("Post-analysis processing failed", e);
            emitterService.sendError(emitter, "Processing failed: " + e.getMessage());
        }
    }

    private String safeString(String s) {
        if (s == null || s.trim().isEmpty()) return "未提供";
        if (s.length() > 5000) return s.substring(0, 5000) + "...";
        return s;
    }

    /**
     * Continue processing after AI analysis is complete (for PDF upload)
     */
    /**
     * Continue processing after AI analysis is complete
     * 解析AI输出并保存到数据库
     */
    private void continueAfterAnalysis(SseEmitter emitter, PaperAnalysisService.PaperAnalysisResult analysis, String aiAnalysis) {
        try {
            // 解析AI输出的结构化信息
            emitterService.sendStepStart(emitter, "parse_analysis", "解析AI分析结果...");
            PaperStructuredInfo info = parsePaperAnalysis(aiAnalysis);
            emitterService.sendStepMessage(emitter, "方法名称: " + (info.getMethodName() != null ? info.getMethodName() : "未识别"));
            emitterService.sendStepMessage(emitter, "方法类别: " + (info.getMethodCategory() != null ? info.getMethodCategory() : "未识别"));
            emitterService.sendStepComplete(emitter, "parse_analysis", "解析完毕");

            // 生成向量（使用解析后的方法描述）
            emitterService.sendStepStart(emitter, "generate_embeddings", "生成向量中...");
            float[] embedding = embeddingService.embedPaper(
                analysis.getTitle(),
                analysis.getAbstractText(),
                info.getMethodDescription(),  // 使用AI解析的方法描述
                null  // 创新点不再使用
            );
            emitterService.sendStepComplete(emitter, "generate_embeddings", "向量生成完毕");

            // 保存到数据库（使用解析后的结构化信息）
            emitterService.sendStepStart(emitter, "save_database", "保存到数据库...");
            Long localId = System.currentTimeMillis();
            Long supabaseId = supabaseVectorService.savePaper(
                localId,
                analysis.getTitle(),
                analysis.getAbstractText(),
                analysis.getAuthors(),
                analysis.getVenue(),
                analysis.getYear(),
                info.getMethodName(),        // 解析后的方法名称
                info.getMethodDescription(), // 解析后的方法描述
                info.getMethodCategory(),    // 解析后的方法类别
                null,                         // 创新点不再使用
                aiAnalysis,
                embedding
            );
            emitterService.sendStepComplete(emitter, "save_database", "保存成功");

            // 返回结果
            Map<String, Object> data = new java.util.HashMap<>();
            data.put("paperId", localId);
            data.put("title", analysis.getTitle() != null ? analysis.getTitle() : "");
            data.put("methodName", info.getMethodName());
            data.put("methodCategory", info.getMethodCategory());
            data.put("methodDescription", info.getMethodDescription());
            data.put("aiAnalysis", aiAnalysis);
            emitterService.sendDone(emitter, data);

            log.info("Paper upload streaming complete: {}, localId={}", analysis.getTitle(), localId);

        } catch (Exception e) {
            log.error("Post-analysis processing failed", e);
            emitterService.sendError(emitter, "Processing failed: " + e.getMessage());
        }
    }

    /**
     * 论文结构化信息DTO
     */
    @Data
    public static class PaperStructuredInfo {
        private String methodName;
        private String methodCategory;
        private String methodDescription;
    }

    /**
     * 解析AI输出的结构化论文信息
     */
    private PaperStructuredInfo parsePaperAnalysis(String aiAnalysis) {
        PaperStructuredInfo info = new PaperStructuredInfo();

        // 提取方法名称
        String methodName = extractSection(aiAnalysis, "方法名称");
        info.setMethodName(methodName);

        // 提取方法类别
        String category = extractSection(aiAnalysis, "方法类别");
        info.setMethodCategory(category);

        // 提取核心方法描述
        String description = extractSection(aiAnalysis, "核心方法描述");
        info.setMethodDescription(description);

        return info;
    }

    /**
     * 从AI分析结果中提取指定章节内容
     */
    private String extractSection(String text, String sectionName) {
        try {
            // 匹配章节名称后的内容，直到下一个##或文本结束
            String pattern = sectionName + "\\s*\\n([^#]+?)(?=\\n##|$)";
            Pattern p = Pattern.compile(pattern, Pattern.DOTALL);
            Matcher m = p.matcher(text);
            if (m.find()) {
                String result = m.group(1).trim();
                // 移除方括号内的提示文字
                result = result.replaceAll("\\[.*?\\]", "").trim();
                return result;
            }
        } catch (Exception e) {
            log.warn("Failed to extract section: {}", sectionName, e);
        }
        return "";
    }

    private String buildCodeAnalysisPrompt(CodeImproveRequest request) {
        return String.format("""
                You are a deep learning code analysis expert. Analyze the following code.

                [User Code]
                %s

                [Language] %s
                [Framework] %s

                Please analyze briefly:
                1. Model type (e.g., CNN, Transformer, ResNet)
                2. Task type (e.g., classification, detection, segmentation)
                3. Main components
                4. Improvement suggestions

                Answer concisely without JSON format.
                """,
                truncateCode(request.getUserCode(), 2000),
                request.getLanguage(),
                request.getFramework());
    }

    private String buildPaperAnalysisPrompt(PaperAnalysisService.PaperAnalysisResult analysis) {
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
                truncateText(analysis.getAbstractText(), 3000));
    }

    private String truncateCode(String code, int maxLength) {
        if (code == null) return "";
        if (code.length() <= maxLength) return code;
        return code.substring(0, maxLength) + "\n... (code truncated)";
    }

    private String truncateText(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }


    /**
     * 文件夹上传流式接口（必须指定关联的论文ID）
     */
    @ApiOperation("Code folder upload with streaming analysis")
    @PostMapping(value = "/folder/upload", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter uploadFolderStream(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam("paperId") Long paperId) {

        SseEmitter emitter = emitterService.createEmitter(600000L);

        CompletableFuture.runAsync(() -> {
            try {
                log.info("开始文件夹上传: {} 个文件, 关联论文ID: {}", files.length, paperId);

                // Step 1: 验证论文ID并加载论文信息
                emitterService.sendStepStart(emitter, "load_paper", "加载论文信息...");
                SupabaseVectorService.PaperInfo paperInfo = supabaseVectorService.getPaperByLocalId(paperId);
                if (paperInfo == null) {
                    emitterService.sendError(emitter, "未找到指定的论文，请先上传该论文");
                    return;
                }
                emitterService.sendStepMessage(emitter, "已关联论文: " + paperInfo.getTitle());
                emitterService.sendStepComplete(emitter, "load_paper", "论文信息加载完毕");

                // Step 2: 分析文件结构
                emitterService.sendStepStart(emitter, "analyze_structure", "分析文件夹结构...");

                List<Map<String, String>> pythonFiles = new java.util.ArrayList<>();
                for (MultipartFile file : files) {
                    String fileName = file.getOriginalFilename();
                    if (fileName != null && fileName.endsWith(".py")) {
                        Map<String, String> fileInfo = new HashMap<>();
                        fileInfo.put("name", fileName);
                        fileInfo.put("path", fileName);
                        fileInfo.put("size", String.valueOf(file.getSize()));
                        pythonFiles.add(fileInfo);
                    }
                }

                emitterService.sendStepMessage(emitter, "找到 " + pythonFiles.size() + " 个 Python 文件");
                emitterService.sendStepComplete(emitter, "analyze_structure", "结构分析完毕");

                // Step 3: 收集代码
                emitterService.sendStepStart(emitter, "collect_code", "收集所有代码文件...");

                StringBuilder allCode = new StringBuilder();
                java.util.List<Map<String, String>> fileList = new java.util.ArrayList<>();

                for (MultipartFile file : files) {
                    String fileName = file.getOriginalFilename();
                    if (fileName != null && fileName.endsWith(".py")) {
                        try {
                            String code = new String(file.getBytes(), java.nio.charset.StandardCharsets.UTF_8);
                            String truncatedCode = code.length() > 3000 ? code.substring(0, 3000) : code;

                            allCode.append("\n\n==== 文件: ").append(fileName).append(" ====\n");
                            allCode.append(truncatedCode);

                            Map<String, String> fileInfo = new HashMap<>();
                            fileInfo.put("name", fileName);
                            fileInfo.put("size", String.valueOf(code.length()));
                            fileList.add(fileInfo);
                        } catch (Exception e) {
                            log.warn("读取文件失败: {}", fileName, e);
                        }
                    }
                }

                emitterService.sendStepMessage(emitter, "已收集 " + fileList.size() + " 个文件，总计 " + (allCode.length() / 1000) + "KB");
                emitterService.sendStepComplete(emitter, "collect_code", "代码收集完毕");

                // Step 4: AI 分析代码（使用论文上下文）
                emitterService.sendStepStart(emitter, "analyze_code", "AI 正在分析代码...");

                String analysisPrompt = buildMultiFileAnalysisPrompt(
                    allCode.toString(), fileList, paperInfo);

                log.info("发送 Prompt 到 LLM，长度: {} 字符", analysisPrompt.length());

                AtomicReference<String> aiAnalysis = new AtomicReference<>("");

                streamingChatLanguageModel.generate(
                    List.of(UserMessage.from(analysisPrompt)),
                    new StreamingResponseHandler<AiMessage>() {
                        @Override
                        public void onNext(String token) {
                            aiAnalysis.updateAndGet(v -> v + token);
                            emitterService.sendContentChunk(emitter, token);
                        }

                        @Override
                        public void onComplete(Response<AiMessage> response) {
                            log.info("代码分析流式输出完毕");
                            emitterService.sendStepComplete(emitter, "analyze_code", "分析完毕");

                            // 返回结果
                            Map<String, Object> data = new HashMap<>();
                            data.put("paperId", paperId);
                            data.put("paperTitle", paperInfo.getTitle());
                            data.put("fileCount", pythonFiles.size());
                            data.put("files", pythonFiles);
                            data.put("aiAnalysis", aiAnalysis.get());
                            emitterService.sendDone(emitter, data);

                            log.info("文件夹上传流式处理完毕: {} 个文件已处理", files.length);
                        }

                        @Override
                        public void onError(Throwable error) {
                            log.error("代码分析流式输出失败", error);
                            emitterService.sendError(emitter, "分析失败: " + error.getMessage());
                        }
                    }
                );

                return;

            } catch (Exception e) {
                log.error("文件夹上传流式处理失败", e);
                emitterService.sendError(emitter, "上传失败: " + e.getMessage());
            }
        });

        return emitter;
    }

    private MultipartFile findMainFile(MultipartFile[] files) {
        // 优先级: train.py > model.py > main.py > 第一个py文件
        List<String> keywords = List.of("train", "main", "model");

        for (String keyword : keywords) {
            for (MultipartFile f : files) {
                String name = f.getOriginalFilename();
                if (name != null && name.toLowerCase().endsWith(".py")) {
                    String baseName = name.substring(0, name.length() - 3).toLowerCase();
                    if (baseName.contains(keyword)) {
                        return f;
                    }
                }
            }
        }

        // 默认返回第一个py文件
        for (MultipartFile f : files) {
            String name = f.getOriginalFilename();
            if (name != null && name.toLowerCase().endsWith(".py")) {
                return f;
            }
        }
        return null;
    }

    private String buildCodeAnalysisPrompt(String code, String fileName) {
        return String.format("""
                You are a deep learning code analysis expert. Analyze the following Python code.

                [File Name]
                %s

                [Code]
                %s

                Please analyze:
                1. Model type (e.g., CNN, Transformer, ResNet, BERT)
                2. Task type (e.g., classification, detection, segmentation, NLP)
                3. Framework (PyTorch, TensorFlow, etc.)
                4. Main components (Conv2d, Linear, Attention, etc.)
                5. Brief improvement suggestions

                Answer in a conversational style, like a smart assistant explaining to a researcher.
                """,
                fileName,
                code.length() > 5000 ? code.substring(0, 5000) + "\n...(truncated)" : code);
    }


    /**
     * 构建多文件代码分析Prompt（包含论文上下文）
     */
    private String buildMultiFileAnalysisPrompt(
            String allCode,
            java.util.List<Map<String, String>> fileList,
            SupabaseVectorService.PaperInfo paperInfo) {

        // 构建论文上下文
        String paperContext = String.format("""
                ## 参考论文信息
                【论文标题】%s
                【方法名称】%s

                【核心方法描述】
                %s
                """,
                paperInfo.getTitle(),
                paperInfo.getMethodName(),
                paperInfo.getMethodDescription());

        // 构建文件列表
        StringBuilder fileListStr = new StringBuilder();
        for (Map<String, String> file : fileList) {
            fileListStr.append("- ").append(file.get("name")).append("\n");
        }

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
                fileListStr.toString(),
                allCode.length() > 20000 ? allCode.substring(0, 20000) + "\n... (代码已截断)" : allCode);
    }

    /**
     * 获取所有论文列表（供前端选择器使用）
     */
    @ApiOperation("Get all papers for selection")
    @GetMapping("/papers/list")
    public List<SupabaseVectorService.PaperInfo> getAllPapers() {
        return supabaseVectorService.getAllPapers();
    }

    /**
     * 根据ID获取论文详情
     */
    @ApiOperation("Get paper detail by ID")
    @GetMapping("/papers/{paperId}")
    public SupabaseVectorService.PaperInfo getPaperDetail(@PathVariable Long paperId) {
        return supabaseVectorService.getPaperByLocalId(paperId);
    }

        @ApiOperation("Health check")
    @GetMapping("/health")
    public String health() {
        return "SSE Streaming Service is ready";
    }
}
