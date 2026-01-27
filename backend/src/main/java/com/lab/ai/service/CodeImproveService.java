package com.lab.ai.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.lab.ai.dto.*;
import com.lab.ai.rag.EmbeddingService;
import com.lab.ai.rag.SupabaseVectorService;
import com.lab.ai.rag.SupabaseVectorSearchService;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 代码改进服务
 * 分析用户代码，检索相关论文，生成改进建议
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CodeImproveService {

    private final ChatLanguageModel chatLanguageModel;
    private final EmbeddingService embeddingService;
    private final PaperCodeService paperCodeService;
    private final SupabaseVectorService supabaseVectorService;
    private final SupabaseVectorSearchService vectorSearchService;

    /**
     * 改进用户代码
     */
    public CodeImproveResult improveCode(CodeImproveRequest request) {
        try {
            // 步骤1: 分析用户代码
            CodeAnalysis analysis = analyzeUserCode(request);
            log.info("代码分析结果: modelType={}, taskType={}", analysis.getModelType(), analysis.getTaskType());

            // 步骤2: 检索相关论文
            List<SupabaseVectorService.PaperInfo> papers = searchRelevantPapers(analysis, request.getImproveTarget());
            log.info("检索到 {} 篇相关论文", papers.size());

            // 步骤3: 获取论文参考代码
            List<CodeChunkWithPaper> referenceCodes = getReferenceCodes(papers, analysis);
            log.info("获取到 {} 个参考代码块", referenceCodes.size());

            // 步骤4: 生成改进代码
            return generateImprovedCode(request, analysis, papers, referenceCodes);

        } catch (Exception e) {
            log.error("代码改进失败", e);
            throw new RuntimeException("代码改进失败: " + e.getMessage());
        }
    }

    /**
     * 分析用户代码
     */
    private CodeAnalysis analyzeUserCode(CodeImproveRequest request) {
        String prompt = buildCodeAnalysisPrompt(request);

        try {
            String result = chatLanguageModel.generate(prompt);
            log.info("AI代码分析返回: {}", result);

            return parseCodeAnalysis(result);
        } catch (Exception e) {
            log.error("解析代码分析失败", e);
            // 返回默认分析结果
            CodeAnalysis fallback = new CodeAnalysis();
            fallback.setModelType("Unknown");
            fallback.setTaskType(request.getTaskDescription() != null ? request.getTaskDescription() : "Unknown");
            fallback.setComponents(List.of());
            fallback.setFramework(request.getFramework());
            fallback.setImprovementSuggestions(new ArrayList<>());
            return fallback;
        }
    }

    /**
     * 检索相关论文（使用向量检索）
     */
    private List<SupabaseVectorService.PaperInfo> searchRelevantPapers(CodeAnalysis analysis, String improveTarget) {
        try {
            // 构建查询文本
            StringBuilder queryBuilder = new StringBuilder();
            queryBuilder.append(analysis.getModelType()).append(" ");
            queryBuilder.append(analysis.getTaskType()).append(" ");

            if (improveTarget != null && !improveTarget.isEmpty()) {
                queryBuilder.append(improveTarget).append(" ");
            } else if (!analysis.getImprovementSuggestions().isEmpty()) {
                queryBuilder.append(analysis.getImprovementSuggestions().get(0).getDescription());
            } else {
                queryBuilder.append("improvement optimization");
            }

            String query = queryBuilder.toString();
            log.info("向量检索查询: {}", query);

            // 使用向量搜索服务检索相关论文
            List<SupabaseVectorSearchService.PaperSearchResult> searchResults =
                    vectorSearchService.searchPapers(query, 3);

            log.info("向量检索结果数: {}, 相似度: {}",
                    searchResults.size(),
                    searchResults.isEmpty() ? "N/A" : searchResults.get(0).getSimilarity());

            // 转换为 PaperInfo
            return searchResults.stream()
                    .map(this::convertToPaperInfo)
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("检索论文失败", e);
            return List.of();
        }
    }

    /**
     * 将 PaperSearchResult 转换为 PaperInfo
     */
    private SupabaseVectorService.PaperInfo convertToPaperInfo(SupabaseVectorSearchService.PaperSearchResult result) {
        SupabaseVectorService.PaperInfo info = new SupabaseVectorService.PaperInfo();
        info.setId(result.getLocalId());
        info.setTitle(result.getTitle());
        info.setAbstractText(result.getAbstractText());
        info.setAuthors(result.getAuthors());
        info.setMethodName(result.getMethodName());
        info.setMethodDescription(result.getMethodDescription());
        info.setMethodCategory(result.getMethodCategory());
        info.setKeyInnovations(result.getKeyInnovations());
        info.setUsageCount(result.getUsageCount());
        return info;
    }

    /**
     * 获取参考代码
     */
    private List<CodeChunkWithPaper> getReferenceCodes(List<SupabaseVectorService.PaperInfo> papers,
                                                        CodeAnalysis analysis) {
        List<CodeChunkWithPaper> result = new ArrayList<>();

        for (SupabaseVectorService.PaperInfo paper : papers) {
            try {
                // 获取该论文的相关代码块
                List<CodeChunk> chunks = paperCodeService.getRelevantChunks(
                    paper.getId(),
                    analysis.getModelType() + " " + analysis.getTaskType(),
                    2  // 每篇论文取2个最相关块
                );

                for (CodeChunk chunk : chunks) {
                    CodeChunkWithPaper withPaper = new CodeChunkWithPaper();
                    withPaper.setChunk(chunk);
                    withPaper.setPaper(paper);
                    result.add(withPaper);
                }

            } catch (Exception e) {
                log.error("获取论文代码失败: paperId={}", paper.getId(), e);
            }
        }

        return result;
    }

    /**
     * 生成改进代码
     */
    private CodeImproveResult generateImprovedCode(CodeImproveRequest request,
                                                    CodeAnalysis analysis,
                                                    List<SupabaseVectorService.PaperInfo> papers,
                                                    List<CodeChunkWithPaper> referenceCodes) {
        String prompt = buildCodeImprovePrompt(request, analysis, papers, referenceCodes);

        try {
            String result = chatLanguageModel.generate(prompt);
            log.info("AI代码改进返回: {}", result);

            return parseCodeImproveResult(request.getUserCode(), papers, result);

        } catch (Exception e) {
            log.error("解析代码改进失败", e);
            // 返回简单结果
            CodeImproveResult fallback = new CodeImproveResult();
            fallback.setOriginalCode(request.getUserCode());
            fallback.setImprovedCode(request.getUserCode() + "\n\n# TODO: Apply improvements based on research papers");
            fallback.setChanges(List.of());
            fallback.setReferences(new ArrayList<>());
            fallback.setExplanation("AI改进失败，请稍后重试");
            return fallback;
        }
    }

    // ==================== Prompt 构建 ====================

    private String buildCodeAnalysisPrompt(CodeImproveRequest request) {
        return String.format("""
            你是一个深度学习代码分析专家。请分析以下代码，提取关键信息。

            【用户代码】
            %s

            【语言】%s
            【框架】%s

            请以JSON格式返回以下信息：
            {
              "modelType": "模型类型，如：CNN, RNN, Transformer, ResNet, ViT, MLP等",
              "taskType": "任务类型，如：classification(分类), detection(检测), segmentation(分割), generation(生成)等",
              "components": ["使用的组件，如：Conv2d, LSTM, Attention, Pooling等"],
              "framework": "确认使用的框架，如：pytorch, tensorflow等",
              "improvementSuggestions": [
                {
                  "type": "改进类型，如：attention(注意力机制), loss(损失函数), architecture(架构改进), training(训练策略)",
                  "description": "具体改进建议，简短描述"
                }
              ]
            }

            请只返回JSON，不要包含其他内容。
            """,
            truncateCode(request.getUserCode(), 3000),
            request.getLanguage(),
            request.getFramework()
        );
    }

    private String buildCodeImprovePrompt(CodeImproveRequest request,
                                          CodeAnalysis analysis,
                                          List<SupabaseVectorService.PaperInfo> papers,
                                          List<CodeChunkWithPaper> referenceCodes) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("你是一个深度学习代码改进专家。请根据参考论文改进用户代码。\n\n");

        // 用户代码
        prompt.append("【用户代码】\n");
        prompt.append(truncateCode(request.getUserCode(), 2000)).append("\n\n");

        // 代码分析
        prompt.append("【代码分析】\n");
        prompt.append(String.format("- 模型类型: %s\n", analysis.getModelType()));
        prompt.append(String.format("- 任务类型: %s\n", analysis.getTaskType()));
        if (!analysis.getImprovementSuggestions().isEmpty()) {
            prompt.append("- 可能的改进方向: ");
            for (ImprovementSuggestion sug : analysis.getImprovementSuggestions()) {
                prompt.append(sug.getDescription()).append("; ");
            }
            prompt.append("\n");
        }
        prompt.append("\n");

        // 参考论文
        if (!papers.isEmpty()) {
            prompt.append("【参考论文】\n");
            for (int i = 0; i < Math.min(papers.size(), 2); i++) {
                SupabaseVectorService.PaperInfo paper = papers.get(i);
                prompt.append(String.format("%d. %s (%d)\n", i + 1, paper.getTitle(), paper.getYear()));
                if (paper.getMethodDescription() != null) {
                    prompt.append(String.format("   方法: %s\n", truncateText(paper.getMethodDescription(), 200)));
                }
            }
            prompt.append("\n");
        }

        // 参考代码片段
        if (!referenceCodes.isEmpty()) {
            prompt.append("【参考代码片段】\n");
            for (int i = 0; i < Math.min(referenceCodes.size(), 3); i++) {
                CodeChunkWithPaper cp = referenceCodes.get(i);
                prompt.append(String.format("--- 来自: %s ---\n", cp.getPaper().getTitle()));
                prompt.append(String.format("// %s: %s\n", cp.getChunk().getChunkType(), cp.getChunk().getName()));
                prompt.append(truncateCode(cp.getChunk().getCodeText(), 800)).append("\n\n");
            }
        }

        prompt.append("""
            请根据以上信息，对用户代码进行改进：

            要求：
            1. 保持用户代码的整体结构和类名
            2. 将参考论文的方法合理集成进去
            3. 添加必要的注释说明改动位置
            4. 确保代码语法正确

            请以JSON格式返回：
            {
              "improvedCode": "完整的改进后代码",
              "changes": [
                {
                  "type": "改动类型",
                  "description": "改动描述",
                  "location": "改动位置说明"
                }
              ],
              "explanation": "整体改动说明"
            }

            请只返回JSON，不要包含其他内容。
            """);

        return prompt.toString();
    }

    // ==================== 解析方法 ====================

    private CodeAnalysis parseCodeAnalysis(String result) {
        try {
            String jsonContent = extractJson(result);
            JSONObject json = JSON.parseObject(jsonContent);

            CodeAnalysis analysis = new CodeAnalysis();
            analysis.setModelType(json.getString("modelType"));
            analysis.setTaskType(json.getString("taskType"));
            analysis.setFramework(json.getString("framework"));

            JSONArray components = json.getJSONArray("components");
            if (components != null) {
                analysis.setComponents(components.stream().map(Object::toString).toList());
            } else {
                analysis.setComponents(List.of());
            }

            JSONArray suggestions = json.getJSONArray("improvementSuggestions");
            if (suggestions != null) {
                List<ImprovementSuggestion> list = new ArrayList<>();
                for (int i = 0; i < suggestions.size(); i++) {
                    JSONObject item = suggestions.getJSONObject(i);
                    ImprovementSuggestion sug = new ImprovementSuggestion();
                    sug.setType(item.getString("type"));
                    sug.setDescription(item.getString("description"));
                    list.add(sug);
                }
                analysis.setImprovementSuggestions(list);
            } else {
                analysis.setImprovementSuggestions(new ArrayList<>());
            }

            return analysis;

        } catch (Exception e) {
            log.error("解析代码分析JSON失败", e);
            throw e;
        }
    }

    private CodeImproveResult parseCodeImproveResult(String originalCode,
                                                      List<SupabaseVectorService.PaperInfo> papers,
                                                      String result) {
        try {
            String jsonContent = extractJson(result);
            JSONObject json = JSON.parseObject(jsonContent);

            CodeImproveResult improveResult = new CodeImproveResult();
            improveResult.setOriginalCode(originalCode);
            improveResult.setImprovedCode(json.getString("improvedCode"));

            // 解析changes
            JSONArray changes = json.getJSONArray("changes");
            List<CodeChange> changeList = new ArrayList<>();
            if (changes != null) {
                for (int i = 0; i < changes.size(); i++) {
                    JSONObject item = changes.getJSONObject(i);
                    CodeChange change = new CodeChange();
                    change.setType(item.getString("type"));
                    change.setDescription(item.getString("description"));
                    change.setLocation(item.getString("location"));
                    changeList.add(change);
                }
            }
            improveResult.setChanges(changeList);

            // 解析references
            List<PaperReference> refList = new ArrayList<>();
            for (SupabaseVectorService.PaperInfo paper : papers) {
                PaperReference ref = new PaperReference();
                ref.setPaperId(paper.getId());
                ref.setTitle(paper.getTitle());
                ref.setMethodName(paper.getMethodName());
                ref.setMethodDescription(paper.getMethodDescription());
                ref.setYear(paper.getYear());
                refList.add(ref);
            }
            improveResult.setReferences(refList);

            improveResult.setExplanation(json.getString("explanation"));

            return improveResult;

        } catch (Exception e) {
            log.error("解析代码改进JSON失败", e);
            throw e;
        }
    }

    // ==================== 辅助方法 ====================

    private String extractJson(String text) {
        text = text.trim();
        int start = text.indexOf("{");
        int end = text.lastIndexOf("}");
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return text;
    }

    private String truncateCode(String code, int maxLength) {
        if (code == null) return "";
        if (code.length() <= maxLength) return code;
        return code.substring(0, maxLength) + "\n... (truncated)";
    }

    private String truncateText(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength) + "...";
    }

    /**
     * 代码块+论文的组合
     */
    @Data
    private static class CodeChunkWithPaper {
        private CodeChunk chunk;
        private SupabaseVectorService.PaperInfo paper;
    }
}
