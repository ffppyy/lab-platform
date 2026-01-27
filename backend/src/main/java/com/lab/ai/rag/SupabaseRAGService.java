package com.lab.ai.rag;

import com.lab.ai.config.LLMConfig;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * RAG（检索增强生成）服务
 * 优化：使用AI分析内容作为RAG上下文，节省token
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupabaseRAGService {

    private final ChatLanguageModel chatLanguageModel;
    private final SupabaseVectorSearchService vectorSearchService;
    private final SupabaseVectorService vectorService;

    public RAGResponse query(String question) {
        try {
            log.info("RAG问答: {}", question);
            List<SupabaseVectorSearchService.PaperSearchResult> papers =
                    vectorSearchService.searchPapers(question, 5);
            if (papers.isEmpty()) {
                return RAGResponse.builder()
                        .question(question)
                        .answer("抱歉，论文库中没有找到相关内容。请先上传相关论文。")
                        .sources(List.of())
                        .build();
            }
            String context = buildContext(papers);
            String answer = generateAnswer(question, context);
            papers.forEach(p -> vectorService.incrementUsageCount(p.getId()));
            return RAGResponse.builder()
                    .question(question)
                    .answer(answer)
                    .sources(papers)
                    .build();
        } catch (Exception e) {
            log.error("RAG问答失败: question={}", question, e);
            throw new RuntimeException("RAG问答失败: " + e.getMessage());
        }
    }

    public CodeImprovementResult improveCode(String code, String goal) {
        try {
            log.info("代码改进RAG: goal={}", goal);
            String query = String.format("改进%s代码 %s", goal, code.length() > 200 ? code.substring(0, 200) : code);
            List<SupabaseVectorSearchService.PaperSearchResult> papers =
                    vectorSearchService.searchPapers(query, 3);
            if (papers.isEmpty()) {
                return CodeImprovementResult.builder()
                        .originalCode(code)
                        .improvedCode(null)
                        .explanation("未找到相关论文，请先上传论文库。")
                        .referencePapers(List.of())
                        .build();
            }
            String context = papers.stream()
                    .map(p -> {
                        String paperContent = p.getAiAnalysis() != null && !p.getAiAnalysis().isEmpty()
                            ? p.getAiAnalysis()
                            : String.format("方法: %s%%n描述: %s", p.getMethodName(), p.getMethodDescription());
                        return String.format("论文: %s%%n%s%%n", p.getTitle(), paperContent);
                    })
                    .collect(Collectors.joining("\n"));
            String prompt = String.format("请根据参考论文改进以下代码。\n\n【参考论文】\n%s\n\n【改进目标】\n%s\n\n【当前代码】\n%s", context, goal, code);
            String result = chatLanguageModel.generate(prompt);
            String improvedCode = extractCode(result);
            String explanation = extractExplanation(result);
            papers.forEach(p -> vectorService.incrementUsageCount(p.getId()));
            return CodeImprovementResult.builder()
                    .originalCode(code)
                    .improvedCode(improvedCode)
                    .explanation(explanation)
                    .referencePapers(papers)
                    .build();
        } catch (Exception e) {
            log.error("代码改进RAG失败", e);
            throw new RuntimeException("代码改进RAG失败: " + e.getMessage());
        }
    }

    public String askAboutPaper(Long paperId, String question) {
        try {
            String prompt = String.format("关于以下论文，请回答问题：%s", question);
            return chatLanguageModel.generate(prompt);
        } catch (Exception e) {
            log.error("论文问答失败: paperId={}", paperId, e);
            throw new RuntimeException("论文问答失败: " + e.getMessage());
        }
    }

    private String buildContext(List<SupabaseVectorSearchService.PaperSearchResult> papers) {
        StringBuilder context = new StringBuilder();
        for (int i = 0; i < papers.size(); i++) {
            SupabaseVectorSearchService.PaperSearchResult paper = papers.get(i);
            String content = paper.getAiAnalysis() != null && !paper.getAiAnalysis().isEmpty()
                ? paper.getAiAnalysis()
                : String.format("方法: %s%%n描述: %s",
                    paper.getMethodName() != null ? paper.getMethodName() : "",
                    paper.getMethodDescription() != null ? paper.getMethodDescription() : "");
            context.append(String.format("【参考论文%d】\n标题: %s\n%s\n相似度: %.2f\n\n",
                i + 1, paper.getTitle(), content, paper.getSimilarity()));
        }
        return context.toString();
    }

    private String generateAnswer(String question, String context) {
        String prompt = String.format("你是研究助手。基于以下论文回答问题。\n\n【参考论文】\n%s\n\n【问题】\n%s", context, question);
        return chatLanguageModel.generate(prompt);
    }

    private String extractCode(String result) {
        int codeStart = result.indexOf("```python");
        if (codeStart >= 0) {
            codeStart = result.indexOf("\n", codeStart) + 1;
            int codeEnd = result.indexOf("```", codeStart);
            if (codeEnd > codeStart) return result.substring(codeStart, codeEnd).trim();
        }
        codeStart = result.indexOf("```");
        if (codeStart >= 0) {
            codeStart = result.indexOf("\n", codeStart) + 1;
            int codeEnd = result.indexOf("```", codeStart);
            if (codeEnd > codeStart) return result.substring(codeStart, codeEnd).trim();
        }
        return null;
    }

    private String extractExplanation(String result) {
        int idx = result.indexOf("====");
        return idx >= 0 ? result.substring(idx + 5).trim() : "";
    }

    @Data
    @Builder
    public static class RAGResponse {
        private String question;
        private String answer;
        private List<SupabaseVectorSearchService.PaperSearchResult> sources;
    }

    @Data
    @Builder
    public static class CodeImprovementResult {
        private String originalCode;
        private String improvedCode;
        private String explanation;
        private List<SupabaseVectorSearchService.PaperSearchResult> referencePapers;
    }
}
