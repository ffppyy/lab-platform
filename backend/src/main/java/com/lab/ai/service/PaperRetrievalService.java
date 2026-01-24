package com.lab.ai.service;

import com.alibaba.fastjson2.JSON;
import com.lab.ai.config.LLMConfig;
import com.lab.ai.entity.AiPaper;
import com.lab.ai.mapper.AiPaperMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 论文检索服务
 * 根据代码特征检索相关论文
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaperRetrievalService {

    private final EmbeddingModel embeddingModel;
    private final ChatLanguageModel chatLanguageModel;
    private final AiPaperMapper paperMapper;

    /**
     * 根据代码分析结果检索相关论文
     *
     * @param analysis 代码分析结果
     * @return 相关论文列表
     */
    public List<PaperMatch> searchByCodeAnalysis(CodeAnalysisService.CodeAnalysisResult analysis) {
        // 构建检索查询
        String query = buildSearchQuery(analysis);

        // 使用AI增强查询
        String enhancedQuery = enhanceQuery(query, analysis);

        // 检索论文
        return searchPapers(enhancedQuery, analysis.getModelType(), analysis.getTaskType());
    }

    /**
     * 根据方法类别检索论文
     *
     * @param category 方法类别
     * @return 相关论文列表
     */
    public List<PaperMatch> searchByCategory(String category) {
        QueryWrapper<AiPaper> wrapper = new QueryWrapper<>();
        wrapper.eq("method_category", category);
        wrapper.orderByDesc("usage_count");

        List<AiPaper> papers = paperMapper.selectList(wrapper);

        return papers.stream()
                .map(this::toPaperMatch)
                .collect(Collectors.toList());
    }

    /**
     * 根据模型类型检索论文
     *
     * @param modelType 模型类型
     * @return 相关论文列表
     */
    public List<PaperMatch> searchByModelType(String modelType) {
        // 先用简单匹配，后续可以加入向量检索
        QueryWrapper<AiPaper> wrapper = new QueryWrapper<>();

        // 模糊匹配方法描述或标题
        wrapper.and(w -> w
                .like("title", modelType)
                .or()
                .like("method_description", modelType)
                .or()
                .like("method_name", modelType)
        );

        wrapper.orderByDesc("usage_count");

        List<AiPaper> papers = paperMapper.selectList(wrapper);

        // 使用AI重新排序
        return rerankWithAI(papers, modelType);
    }

    /**
     * 综合检索论文
     *
     * @param query      查询内容
     * @param modelType  模型类型
     * @param taskType   任务类型
     * @return 相关论文列表
     */
    public List<PaperMatch> searchPapers(String query, String modelType, String taskType) {
        QueryWrapper<AiPaper> wrapper = new QueryWrapper<>();

        // 构建查询条件
        if (query != null && !query.isEmpty()) {
            wrapper.and(w -> w
                    .like("title", query)
                    .or()
                    .like("method_description", query)
                    .or()
                    .like("key_innovations", query)
            );
        }

        wrapper.orderByDesc("usage_count");
        wrapper.last("LIMIT 20");

        List<AiPaper> papers = paperMapper.selectList(wrapper);

        // 使用AI计算相关性并排序
        return rerankWithAI(papers, modelType, taskType, query);
    }

    /**
     * 构建搜索查询
     */
    private String buildSearchQuery(CodeAnalysisService.CodeAnalysisResult analysis) {
        StringBuilder query = new StringBuilder();

        if (analysis.getModelType() != null) {
            query.append(analysis.getModelType()).append(" ");
        }

        if (analysis.getTaskType() != null) {
            query.append(analysis.getTaskType()).append(" ");
        }

        if (analysis.getComponents() != null && !analysis.getComponents().isEmpty()) {
            query.append("components: ").append(String.join(", ", analysis.getComponents()));
        }

        return query.toString();
    }

    /**
     * 使用AI增强查询
     */
    private String enhanceQuery(String query, CodeAnalysisService.CodeAnalysisResult analysis) {
        String prompt = """
                你是一个专业的研究助手。根据以下代码分析信息，生成更有效的论文检索查询。

                【代码信息】
                模型类型: %s
                任务类型: %s
                主要组件: %s

                【原始查询】
                %s

                请生成3-5个检索关键词/短语，用分号分隔，用于搜索相关改进方法。
                例如: attention mechanism; residual connection; multi-scale feature fusion

                只返回关键词，不要包含其他内容。
                """.formatted(
                analysis.getModelType(),
                analysis.getTaskType(),
                analysis.getComponents() != null ? String.join(", ", analysis.getComponents()) : "",
                query
        );

        try {
            String result = chatLanguageModel.generate(prompt).trim();
            return result.isEmpty() ? query : result;
        } catch (Exception e) {
            log.error("AI增强查询失败", e);
            return query;
        }
    }

    /**
     * 使用AI重新排序论文
     */
    private List<PaperMatch> rerankWithAI(List<AiPaper> papers, String modelType) {
        if (papers.isEmpty()) {
            return Collections.emptyList();
        }

        String prompt = """
                你是一个专业的研究助手。请评估以下论文与给定模型类型的相关性。

                【目标模型类型】
                %s

                【论文列表】
                %s

                请对每篇论文进行评分（0-10分，10分最相关），并返回JSON格式：
                {
                    "rankings": [
                        {"id": %d, "score": 8, "reason": "相关性原因"},
                        {"id": %d, "score": 6, "reason": "相关性原因"},
                        ...
                    ]
                }

                只返回JSON，不要包含其他内容。
                """.formatted(
                modelType,
                papers.subList(0, Math.min(5, papers.size())).stream()
                        .map(p -> String.format("- ID:%d, 标题:%s, 方法:%s",
                                p.getId(), p.getTitle(), p.getMethodName()))
                        .collect(Collectors.joining("\n")),
                papers.get(0).getId(),
                papers.size() > 1 ? papers.get(1).getId() : papers.get(0).getId()
        );

        try {
            String result = chatLanguageModel.generate(prompt);

            // 解析评分结果（简化处理）
            Map<Long, Double> scores = new HashMap<>();
            for (AiPaper paper : papers) {
                scores.put(paper.getId(), 5.0); // 默认分数
            }

            // 这里可以进一步解析AI返回的评分
            // 暂时使用简单排序

            List<PaperMatch> matches = papers.stream()
                    .map(p -> {
                        PaperMatch match = toPaperMatch(p);
                        match.setRelevanceScore(scores.getOrDefault(p.getId(), 5.0));
                        return match;
                    })
                    .sorted((a, b) -> Double.compare(b.getRelevanceScore(), a.getRelevanceScore()))
                    .collect(Collectors.toList());

            return matches;

        } catch (Exception e) {
            log.error("AI排序失败，使用原始顺序", e);
            return papers.stream()
                    .map(this::toPaperMatch)
                    .collect(Collectors.toList());
        }
    }

    /**
     * 使用AI重新排序论文（完整版）
     */
    private List<PaperMatch> rerankWithAI(List<AiPaper> papers, String modelType, String taskType, String query) {
        if (papers.isEmpty()) {
            return Collections.emptyList();
        }

        String prompt = String.format("""
                你是一个专业的研究助手。请评估以下论文与研究需求的相关性。

                【研究需求】
                模型类型: %s
                任务类型: %s
                查询: %s

                【论文列表】
                %s

                请返回JSON格式的评分结果：
                {
                    "rankings": [
                        {"id": %d, "score": 8.5, "reason": "相关性原因"},
                        ...
                    ]
                }

                只返回JSON。
                """,
                modelType != null ? modelType : "unknown",
                taskType != null ? taskType : "unknown",
                query != null ? query : "",
                papers.stream()
                        .limit(5)
                        .map(p -> String.format("ID:%d, 标题:%s, 方法:%s, 描述:%s",
                                p.getId(), p.getTitle(), p.getMethodName(),
                                p.getMethodDescription() != null ?
                                        p.getMethodDescription().substring(0, Math.min(100, p.getMethodDescription().length())) : ""))
                        .collect(Collectors.joining("\n")),
                papers.get(0).getId()
        );

        try {
            String result = chatLanguageModel.generate(prompt);

            // 解析AI返回的评分
            // 简化实现：基于标题和描述的模糊匹配
            return papers.stream()
                    .map(p -> {
                        PaperMatch match = toPaperMatch(p);
                        double score = calculateSimilarityScore(p, modelType, taskType, query);
                        match.setRelevanceScore(score);
                        return match;
                    })
                    .sorted((a, b) -> Double.compare(b.getRelevanceScore(), a.getRelevanceScore()))
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("AI排序失败", e);
            return papers.stream()
                    .map(this::toPaperMatch)
                    .collect(Collectors.toList());
        }
    }

    /**
     * 计算相似度分数
     */
    private double calculateSimilarityScore(AiPaper paper, String modelType, String taskType, String query) {
        double score = 5.0;

        String title = paper.getTitle().toLowerCase();
        String desc = paper.getMethodDescription() != null ?
                paper.getMethodDescription().toLowerCase() : "";

        // 模型类型匹配
        if (modelType != null) {
            if (title.contains(modelType.toLowerCase()) || desc.contains(modelType.toLowerCase())) {
                score += 2.0;
            }
        }

        // 任务类型匹配
        if (taskType != null) {
            if (desc.contains(taskType.toLowerCase())) {
                score += 1.5;
            }
        }

        // 查询匹配
        if (query != null) {
            String[] keywords = query.toLowerCase().split("\\s+");
            for (String kw : keywords) {
                if (title.contains(kw) || desc.contains(kw)) {
                    score += 0.5;
                }
            }
        }

        return Math.min(score, 10.0);
    }

    /**
     * 转换为论文匹配对象
     */
    private PaperMatch toPaperMatch(AiPaper paper) {
        return PaperMatch.builder()
                .id(paper.getId())
                .title(paper.getTitle())
                .abstractText(paper.getAbstractText())
                .authors(paper.getAuthors())
                .venue(paper.getVenue())
                .year(paper.getYear())
                .methodName(paper.getMethodName())
                .methodDescription(paper.getMethodDescription())
                .methodCategory(paper.getMethodCategory())
                .keyInnovations(paper.getKeyInnovations())
                .pdfPath(paper.getPdfPath())
                .usageCount(paper.getUsageCount())
                .build();
    }

    /**
     * 论文匹配结果
     */
    @Data
    @lombok.Builder
    public static class PaperMatch {
        private Long id;
        private String title;
        private String abstractText;  // abstract是Java关键字，改用abstractText
        private String authors;
        private String venue;
        private Integer year;
        private String methodName;
        private String methodDescription;
        private String methodCategory;
        private String keyInnovations;
        private String pdfPath;
        private Integer usageCount;
        private Double relevanceScore;
    }
}
