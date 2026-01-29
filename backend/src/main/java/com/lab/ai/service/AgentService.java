package com.lab.ai.service;

import com.lab.ai.config.UserModelFactory;
import com.lab.ai.dto.AgentDTO;
import com.lab.ai.service.TempFileService.FileInfo;
import com.lab.ai.rag.EmbeddingService;
import com.lab.ai.rag.SupabaseVectorSearchService;
import com.lab.ai.rag.SupabaseVectorSearchService.PaperSearchResult;
import com.lab.ai.rag.SupabaseVectorService;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.StreamingResponseHandler;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

/**
 * 超级智能体服务
 * 统一处理代码改进和智能问答
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentService {

    private final StreamingEmitterService emitterService;
    private final TempFileService tempFileService;
    private final SupabaseVectorSearchService vectorSearchService;
    private final SupabaseVectorService vectorService;
    private final EmbeddingService embeddingService;
    private final UserModelFactory userModelFactory;

    /**
     * 会话存储: sessionId -> SessionContext
     */
    private final Map<String, SessionContext> sessions = new ConcurrentHashMap<>();

    /**
     * 处理聊天请求
     */
    public SseEmitter processChat(AgentDTO.ChatRequest request, Long userId) {
        SseEmitter emitter = emitterService.createEmitter();

        // 生成会话ID
        String sessionId = request.getSessionId() != null && !request.getSessionId().isEmpty()
            ? request.getSessionId()
            : UUID.randomUUID().toString();

        CompletableFuture.runAsync(() -> {
            try {
                log.info("处理智能体请求: sessionId={}, message={}", sessionId,
                    request.getMessage() != null ? request.getMessage().substring(0, Math.min(50, request.getMessage().length())) : "");

                // 获取用户上传的文件内容
                List<FileInfo> files = getFilesFromRequest(request, userId);

                // 第一步：意图识别
                emitterService.sendStepStart(emitter, "intent_detection", "正在分析你的需求...");
                String intent = detectIntent(request.getMessage(), files);

                emitterService.sendStepMessage(emitter, "识别意图: " + getIntentDescription(intent));
                emitterService.sendStepComplete(emitter, "intent_detection", "意图识别完成");

                // 根据意图处理
                switch (intent) {
                    case "CODE_IMPROVEMENT" ->
                        handleCodeImprovement(emitter, sessionId, request.getMessage(), files, userId);
                    case "CODE_ANALYSIS" -> handleCodeAnalysis(emitter, request.getMessage(), files, userId);
                    case "QA" -> handleQuestionAnswer(emitter, request.getMessage(), files, userId);
                    default -> handleQuestionAnswer(emitter, request.getMessage(), files, userId);
                }

            } catch (Exception e) {
                log.error("处理请求失败: sessionId={}", sessionId, e);
                emitterService.sendError(emitter, "处理失败: " + e.getMessage());
            }
        });

        return emitter;
    }

    /**
     * 意图识别
     */
    private String detectIntent(String message, List<FileInfo> files) {
        // 构建意图识别Prompt
        String intentPrompt = String.format("""
            你是一个意图分类器。请根据用户输入判断用户的意图。

            用户输入: %s

            %s

            请只输出以下其中一种意图类型：
            - QA: 纯技术问题，没有涉及代码
            - CODE_ANALYSIS: 用户上传了代码，想要了解代码的功能、结构等
            - CODE_IMPROVEMENT: 用户明确要求改进、优化、修改代码

            只输出意图类型，不要输出其他内容。
            """,
            message != null ? message : "",
            !files.isEmpty() ? "用户上传了 " + files.size() + " 个代码文件" : "用户没有上传代码文件");

        try {
            // 使用默认模型进行意图识别（不需要用户配置）
            dev.langchain4j.model.chat.ChatLanguageModel intentModel =
                dev.langchain4j.model.openai.OpenAiChatModel.builder()
                    .baseUrl("https://open.bigmodel.cn/api/paas/v4")
                    .apiKey("37463272651f4b00aed07186e10feccb.y7cSMnk0aI5HAfM8")
                    .modelName("glm-4-flash")
                    .timeout(Duration.ofSeconds(30))
                    .maxTokens(50)
                    .build();

            String result = intentModel.generate(intentPrompt);
            String intent = result.trim().toUpperCase();

            // 验证返回的意图是否有效
            if (intent.contains("CODE_IMPROVEMENT") || intent.contains("IMPROVE") ||
                message != null && (message.contains("改进") || message.contains("优化") ||
                message.contains("修改") || message.contains("提升"))) {
                return "CODE_IMPROVEMENT";
            } else if (!files.isEmpty() && (intent.contains("CODE_ANALYSIS") ||
                intent.contains("ANALYZE") || message != null && message.contains("分析"))) {
                return "CODE_ANALYSIS";
            } else {
                return "QA";
            }
        } catch (Exception e) {
            log.warn("意图识别失败，使用默认策略", e);
            // 如果有文件且有改进相关关键词，判定为代码改进
            if (!files.isEmpty() && message != null &&
                (message.contains("改进") || message.contains("优化") || message.contains("修改"))) {
                return "CODE_IMPROVEMENT";
            }
            return !files.isEmpty() ? "CODE_ANALYSIS" : "QA";
        }
    }

    /**
     * 获取意图描述
     */
    private String getIntentDescription(String intent) {
        return switch (intent) {
            case "CODE_IMPROVEMENT" -> "代码改进";
            case "CODE_ANALYSIS" -> "代码分析";
            case "QA" -> "智能问答";
            default -> "通用对话";
        };
    }

    /**
     * 处理代码改进
     */
    private void handleCodeImprovement(SseEmitter emitter, String sessionId,
                                      String message, List<FileInfo> files, Long userId) {
        if (files.isEmpty()) {
            emitterService.sendError(emitter, "请先上传需要改进的代码文件");
            return;
        }

        // 第二步：分析用户代码
        emitterService.sendStepStart(emitter, "analyze_code", "正在分析你的代码...");

        String codeSummary = summarizeUserCode(files);
        emitterService.sendStepMessage(emitter, "识别到: " + codeSummary);

        // 第三步：检索相关论文
        emitterService.sendStepComplete(emitter, "analyze_code", "代码分析完成");
        emitterService.sendStepStart(emitter, "search_papers", "正在搜索相关论文...");

        String searchQuery = buildSearchQuery(message, files, codeSummary);
        List<PaperSearchResult> papers = vectorSearchService.searchPapers(searchQuery, 5);

        if (papers.isEmpty()) {
            emitterService.sendStepMessage(emitter, "未找到相关论文，将使用通用知识改进代码");
            emitterService.sendStepComplete(emitter, "search_papers", "论文搜索完成");

            // 直接改进代码
            generateCodeImprovementWithoutPapers(emitter, message, files, userId);
        } else {
            emitterService.sendStepMessage(emitter, "找到 " + papers.size() + " 篇相关论文");
            emitterService.sendStepComplete(emitter, "search_papers", "论文搜索完成");

            // 保存会话上下文，等待用户选择论文
            SessionContext context = new SessionContext();
            context.setSessionId(sessionId);
            context.setIntent("CODE_IMPROVEMENT");
            context.setUserMessage(message);
            context.setFiles(files);
            context.setPapers(papers);
            context.setUserId(userId);
            sessions.put(sessionId, context);

            // 发送论文列表供用户选择
            Map<String, Object> data = new HashMap<>();
            data.put("awaitingPaperSelection", true);
            data.put("sessionId", sessionId);
            data.put("papers", papers);
            data.put("message", "请选择一篇论文作为改进参考：");
            emitterService.sendDone(emitter, data);
        }
    }

    /**
     * 用户选择论文后继续代码改进
     */
    public SseEmitter continueImproveWithPaper(AgentDTO.ContinueImproveRequest request) {
        SseEmitter emitter = emitterService.createEmitter();

        CompletableFuture.runAsync(() -> {
            try {
                SessionContext context = sessions.get(request.getSessionId());
                if (context == null) {
                    emitterService.sendError(emitter, "会话不存在或已过期");
                    return;
                }

                // 获取用户选择的论文
                SupabaseVectorService.PaperInfo selectedPaper =
                    vectorService.getPaperByLocalId(request.getPaperId());

                if (selectedPaper == null) {
                    emitterService.sendError(emitter, "未找到选择的论文");
                    return;
                }

                log.info("用户选择论文: {}", selectedPaper.getTitle());

                emitterService.sendStepStart(emitter, "load_paper_code", "正在加载论文关联代码...");

                // 查找论文关联的代码
                List<SupabaseVectorService.CoreCodeInfo> relatedCodes =
                    vectorService.getCoreCodesByPaperId(request.getPaperId());

                emitterService.sendStepMessage(emitter,
                    relatedCodes.isEmpty() ? "该论文暂无关联代码" : "找到 " + relatedCodes.size() + " 段关联代码");
                emitterService.sendStepComplete(emitter, "load_paper_code", "代码加载完成");

                // 第五步：生成改进代码
                emitterService.sendStepStart(emitter, "generate_improvement", "正在生成改进方案...");

                generateCodeImprovementWithReference(emitter, context, selectedPaper, relatedCodes, request.getSessionId());

            } catch (Exception e) {
                log.error("继续代码改进失败", e);
                emitterService.sendError(emitter, "处理失败: " + e.getMessage());
            }
        });

        return emitter;
    }

    /**
     * 生成代码改进（基于参考论文和代码）
     */
    private void generateCodeImprovementWithReference(SseEmitter emitter,
                                                     SessionContext context,
                                                     SupabaseVectorService.PaperInfo paper,
                                                     List<SupabaseVectorService.CoreCodeInfo> relatedCodes,
                                                     String sessionId) {
        // 构建用户代码内容
        StringBuilder userCode = new StringBuilder();
        for (FileInfo file : context.getFiles()) {
            userCode.append("\n==== 文件: ").append(file.getOriginalName()).append(" ====\n");
            userCode.append(file.getContent()).append("\n");
        }

        // 构建参考代码内容
        StringBuilder referenceCode = new StringBuilder();
        if (!relatedCodes.isEmpty()) {
            for (SupabaseVectorService.CoreCodeInfo codeInfo : relatedCodes) {
                referenceCode.append("\n==== 参考代码 ====\n");
                referenceCode.append(codeInfo.getCodeText()).append("\n");
            }
        }

        String prompt = buildCodeImprovementPrompt(
            context.getUserMessage(),
            userCode.toString(),
            paper,
            referenceCode.toString()
        );

        log.info("代码改进 prompt 长度: {}, 用户消息: {}", prompt.length(), context.getUserMessage());
        log.debug("代码改进 prompt 内容: {}", prompt);

        AtomicReference<String> fullResult = new AtomicReference<>("");

        try {
            getStreamingModelForUser(context.getUserId()).generate(
                List.of(UserMessage.from(prompt)),
                new StreamingResponseHandler<AiMessage>() {
                    @Override
                    public void onNext(String token) {
                        log.debug("收到 token: {}", token.length() > 50 ? token.substring(0, 50) + "..." : token);
                        fullResult.updateAndGet(v -> v + token);
                        emitterService.sendContentChunk(emitter, token);
                    }

                    @Override
                    public void onComplete(Response<AiMessage> response) {
                        log.info("代码改进生成完成, 总长度: {}", fullResult.get().length());
                        emitterService.sendStepComplete(emitter, "generate_improvement", "改进方案生成完成");

                        Map<String, Object> data = new HashMap<>();
                        data.put("result", fullResult.get());
                        data.put("referencePaper", paper.getTitle());
                        data.put("hasReferenceCode", !relatedCodes.isEmpty());
                        emitterService.sendDone(emitter, data);

                        // 清理用户上传的临时文件
                        cleanupUserFiles(context);

                        // 清理会话（在流式输出完成后）
                        sessions.remove(sessionId);
                    }

                    @Override
                    public void onError(Throwable error) {
                        log.error("代码改进生成失败", error);
                        emitterService.sendError(emitter, "生成失败: " + error.getMessage());
                        // 清理用户上传的临时文件
                        cleanupUserFiles(context);
                    }
                }
            );
            log.info("streamingChatLanguageModel.generate 调用已提交");
        } catch (Exception e) {
            log.error("调用 LLM 生成代码改进时发生异常", e);
            emitterService.sendError(emitter, "调用 LLM 失败: " + e.getMessage());
        }
    }

    /**
     * 生成代码改进（无论文参考）
     */
    private void generateCodeImprovementWithoutPapers(SseEmitter emitter,
                                                     String message,
                                                     List<FileInfo> files,
                                                     Long userId) {
        StringBuilder userCode = new StringBuilder();
        for (FileInfo file : files) {
            userCode.append("\n==== 文件: ").append(file.getOriginalName()).append(" ====\n");
            userCode.append(file.getContent()).append("\n");
        }

        String prompt = String.format("""
            你是一位深度学习代码改进专家。

            【用户需求】
            %s

            【用户代码】
            %s

            请提供改进建议和改进后的代码。输出格式：

            === 改进说明 ===
            [详细说明为什么这样改，改进了什么]

            === 改进代码 ===
            ```python
            [完整的改进后代码]
            ```
            """,
            message != null ? message : "请改进这段代码",
            userCode.toString());

        AtomicReference<String> fullResult = new AtomicReference<>("");

        getStreamingModelForUser(userId).generate(
            List.of(UserMessage.from(prompt)),
            new StreamingResponseHandler<AiMessage>() {
                @Override
                public void onNext(String token) {
                    fullResult.updateAndGet(v -> v + token);
                    emitterService.sendContentChunk(emitter, token);
                }

                @Override
                public void onComplete(Response<AiMessage> response) {
                    log.info("代码改进生成完成（无论文参考）");
                    emitterService.sendStepComplete(emitter, "generate_improvement", "改进方案生成完成");

                    Map<String, Object> data = new HashMap<>();
                    data.put("result", fullResult.get());
                    emitterService.sendDone(emitter, data);

                    // 清理用户上传的临时文件
                    cleanupUserFilesDirectly(files);
                }

                @Override
                public void onError(Throwable error) {
                    log.error("代码改进生成失败", error);
                    emitterService.sendError(emitter, "生成失败: " + error.getMessage());
                    // 清理用户上传的临时文件
                    cleanupUserFilesDirectly(files);
                }
            }
        );
    }

    /**
     * 处理代码分析
     */
    private void handleCodeAnalysis(SseEmitter emitter, String message, List<FileInfo> files, Long userId) {
        emitterService.sendStepStart(emitter, "analyze_code", "正在分析代码...");

        StringBuilder allCode = new StringBuilder();
        for (FileInfo file : files) {
            allCode.append("\n==== 文件: ").append(file.getOriginalName()).append(" ====\n");
            // 限制代码长度
            String content = file.getContent();
            if (content.length() > 5000) {
                content = content.substring(0, 5000) + "\n... (代码已截断)";
            }
            allCode.append(content).append("\n");
        }

        String prompt = String.format("""
            你是一位深度学习代码分析专家。

            【用户问题】
            %s

            【代码文件】
            %s

            请分析这些代码，包括：
            1. 模型类型和架构
            2. 主要组件和模块
            3. 训练方式和损失函数
            4. 可以改进的地方

            用简洁易懂的方式回答。
            """,
            message != null ? message : "请分析这段代码",
            allCode.toString());

        AtomicReference<String> fullResult = new AtomicReference<>("");

        getStreamingModelForUser(userId).generate(
            List.of(UserMessage.from(prompt)),
            new StreamingResponseHandler<AiMessage>() {
                @Override
                public void onNext(String token) {
                    fullResult.updateAndGet(v -> v + token);
                    emitterService.sendContentChunk(emitter, token);
                }

                @Override
                public void onComplete(Response<AiMessage> response) {
                    log.info("代码分析完成");
                    emitterService.sendStepComplete(emitter, "analyze_code", "分析完成");

                    Map<String, Object> data = new HashMap<>();
                    data.put("result", fullResult.get());
                    emitterService.sendDone(emitter, data);

                    // 清理用户上传的临时文件
                    cleanupUserFilesDirectly(files);
                }

                @Override
                public void onError(Throwable error) {
                    log.error("代码分析失败", error);
                    emitterService.sendError(emitter, "分析失败: " + error.getMessage());
                    // 清理用户上传的临时文件
                    cleanupUserFilesDirectly(files);
                }
            }
        );
    }

    /**
     * 处理问答
     */
    private void handleQuestionAnswer(SseEmitter emitter, String message, List<FileInfo> files, Long userId) {
        emitterService.sendStepStart(emitter, "search_knowledge", "正在检索相关知识...");

        // 检索论文
        List<PaperSearchResult> papers = vectorSearchService.searchPapers(message, 5);

        String paperContext = "";
        if (!papers.isEmpty()) {
            paperContext = buildPaperContext(papers);
            emitterService.sendStepMessage(emitter, "找到 " + papers.size() + " 篇相关论文");

            // 增加使用计数
            papers.forEach(p -> {
                try {
                    vectorService.incrementUsageCount(p.getId());
                } catch (Exception e) {
                    // ignore
                }
            });
        } else {
            emitterService.sendStepMessage(emitter, "未找到相关论文，将使用知识库回答");
        }

        emitterService.sendStepComplete(emitter, "search_knowledge", "检索完成");

        emitterService.sendStepStart(emitter, "generate_answer", "AI 正在回答...");

        // 添加用户代码上下文（如果有）
        String codeContext = "";
        if (!files.isEmpty()) {
            StringBuilder codeBuilder = new StringBuilder("\n【用户上传的代码】\n");
            for (FileInfo file : files) {
                codeBuilder.append("文件: ").append(file.getOriginalName()).append("\n");
                String content = file.getContent();
                if (content.length() > 2000) {
                    content = content.substring(0, 2000) + "...";
                }
                codeBuilder.append(content).append("\n\n");
            }
            codeContext = codeBuilder.toString();
        }

        String prompt = buildQAPrompt(message, paperContext, codeContext, papers.isEmpty());

        AtomicReference<String> fullAnswer = new AtomicReference<>("");

        getStreamingModelForUser(userId).generate(
            List.of(UserMessage.from(prompt)),
            new StreamingResponseHandler<AiMessage>() {
                @Override
                public void onNext(String token) {
                    fullAnswer.updateAndGet(v -> v + token);
                    emitterService.sendContentChunk(emitter, token);
                }

                @Override
                public void onComplete(Response<AiMessage> response) {
                    log.info("问答完成");
                    emitterService.sendStepComplete(emitter, "generate_answer", "回答完成");

                    Map<String, Object> data = new HashMap<>();
                    data.put("answer", fullAnswer.get());
                    data.put("sources", papers);
                    emitterService.sendDone(emitter, data);
                }

                @Override
                public void onError(Throwable error) {
                    log.error("问答失败", error);
                    emitterService.sendError(emitter, "回答失败: " + error.getMessage());
                }
            }
        );
    }

    // ==================== 辅助方法 ====================

    private List<FileInfo> getFilesFromRequest(AgentDTO.ChatRequest request, Long userId) {
        List<FileInfo> result = new ArrayList<>();

        if (request.getFileIds() != null && !request.getFileIds().isEmpty()) {
            for (String fileId : request.getFileIds()) {
                FileInfo fileInfo = tempFileService.getFileInfo(fileId);
                if (fileInfo != null) {
                    result.add(fileInfo);
                }
            }
        }

        // 如果没有指定文件，获取用户最近上传的文件
        if (result.isEmpty() && userId != null) {
            result = tempFileService.getUserFiles(userId);
        }

        return result;
    }

    private String summarizeUserCode(List<FileInfo> files) {
        if (files.isEmpty()) {
            return "无代码文件";
        }

        StringBuilder summary = new StringBuilder();
        for (FileInfo file : files) {
            summary.append(file.getOriginalName()).append(" (")
                .append(file.getContent().length()).append(" 字符), ");
        }

        if (summary.length() > 2) {
            summary.setLength(summary.length() - 2);
        }

        return summary.toString();
    }

    /**
     * 清理用户上传的临时文件
     */
    private void cleanupUserFiles(SessionContext context) {
        if (context == null || context.getFiles() == null) {
            return;
        }
        for (FileInfo file : context.getFiles()) {
            if (file.getFileId() != null) {
                tempFileService.deleteFile(file.getFileId());
                log.info("已清理临时文件: {}", file.getOriginalName());
            }
        }
    }

    /**
     * 清理用户上传的临时文件（直接传入文件列表）
     */
    private void cleanupUserFilesDirectly(List<FileInfo> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        for (FileInfo file : files) {
            if (file.getFileId() != null) {
                tempFileService.deleteFile(file.getFileId());
                log.info("已清理临时文件: {}", file.getOriginalName());
            }
        }
    }

    private String buildSearchQuery(String message, List<FileInfo> files, String codeSummary) {
        StringBuilder query = new StringBuilder();

        if (message != null && !message.isEmpty()) {
            query.append(message);
        }

        // 从代码中提取关键信息
        for (FileInfo file : files) {
            String content = file.getContent().toLowerCase();

            // 常见模型类型
            if (content.contains("resnet")) query.append(" ResNet");
            if (content.contains("transformer") || content.contains("attention")) query.append(" Transformer");
            if (content.contains("lstm") || content.contains("rnn")) query.append(" LSTM RNN");
            if (content.contains("gan") || content.contains("generator")) query.append(" GAN");
            if (content.contains("vit") || content.contains("vision transformer")) query.append(" VisionTransformer");
            if (content.contains("yolo")) query.append(" YOLO");
            if (content.contains("bert")) query.append(" BERT");
        }

        return query.toString();
    }

    private String buildPaperContext(List<PaperSearchResult> papers) {
        StringBuilder context = new StringBuilder();
        for (int i = 0; i < papers.size(); i++) {
            PaperSearchResult paper = papers.get(i);
            String content = paper.getAiAnalysis() != null && !paper.getAiAnalysis().isEmpty()
                ? paper.getAiAnalysis()
                : String.format("方法: %s\n描述: %s",
                    paper.getMethodName() != null ? paper.getMethodName() : "",
                    paper.getMethodDescription() != null ? paper.getMethodDescription() : "");

            context.append(String.format("【参考论文%d】\n标题: %s\n%s\n相似度: %.2f\n\n",
                i + 1, paper.getTitle(), content, paper.getSimilarity()));
        }
        return context.toString();
    }

    private String buildQAPrompt(String question, String paperContext, String codeContext, boolean noPapers) {
        if (noPapers) {
            return String.format("你是研究助手。请回答以下问题。\n\n%s\n\n【问题】\n%s\n\n注意：论文库中暂时没有找到相关的参考论文，请根据你的知识库回答问题。",
                codeContext, question);
        } else {
            return String.format("你是研究助手。请参考以下论文回答问题，如果论文内容与问题不相关，可以结合自己的知识进行回答。\n\n【参考论文】\n%s\n\n%s\n\n【问题】\n%s",
                paperContext, codeContext, question);
        }
    }

    private String buildCodeImprovementPrompt(String userMessage, String userCode,
                                              SupabaseVectorService.PaperInfo paper,
                                              String referenceCode) {
        return String.format("""
            你是一位深度学习代码改进专家。请根据参考论文的方法来改进用户代码。

            【用户需求】
            %s

            【用户代码】
            %s

            【参考论文】
            标题: %s
            方法名称: %s

            【核心方法描述】
            %s

            【论文关联的参考代码】
            %s

            请按照以下格式输出：

            === 改进说明 ===
            [说明参考了论文的什么方法，为什么这样改进，改进了什么]

            === 改进代码 ===
            ```python
            [完整的改进后代码]
            ```
            """,
            userMessage != null ? userMessage : "请根据论文方法改进代码",
            userCode,
            paper.getTitle(),
            paper.getMethodName() != null ? paper.getMethodName() : "未命名",
            paper.getMethodDescription() != null ? paper.getMethodDescription() : "无描述",
            !referenceCode.isEmpty() ? referenceCode : "【提示】该论文暂无关联代码，请根据论文的【核心方法描述】中的技术思路，用代码实现该方法来改进用户代码。");
    }

    /**
     * 为用户创建流式 ChatLanguageModel
     * 根据用户配置动态创建模型
     */
    private StreamingChatLanguageModel getStreamingModelForUser(Long userId) {
        UserModelFactory.ModelConfig config = userModelFactory.createStreamingModelConfigForUser(userId);

        return OpenAiStreamingChatModel.builder()
                .baseUrl(config.baseUrl())
                .apiKey(config.apiKey())
                .modelName(config.modelName())
                .temperature(config.temperature())
                .maxTokens(config.maxTokens())
                .timeout(Duration.ofSeconds(300))
                .build();
    }

    /**
     * 会话上下文
     */
    @Data
    public static class SessionContext {
        private String sessionId;
        private String intent;
        private String userMessage;
        private List<FileInfo> files;
        private List<PaperSearchResult> papers;
        private Long userId;
        private long createdAt = System.currentTimeMillis();
    }
}
