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
 * 整合向量检索和LLM生成
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupabaseRAGService {

    private final ChatLanguageModel chatLanguageModel;
    private final SupabaseVectorSearchService vectorSearchService;
    private final SupabaseVectorService vectorService;

    /**
     * RAG问答
     *
     * @param question 用户问题
     * @return RAG响应
     */
    public RAGResponse query(String question) {
        try {
            log.info("RAG问答: {}", question);

            // 1. 向量检索相关论文
            List<SupabaseVectorSearchService.PaperSearchResult> papers =
                    vectorSearchService.searchPapers(question, 5);

            if (papers.isEmpty()) {
                return RAGResponse.builder()
                        .question(question)
                        .answer("抱歉，论文库中没有找到相关内容。请先上传相关论文。")
                        .sources(List.of())
                        .build();
            }

            // 2. 构建上下文
            String context = buildContext(papers);

            // 3. LLM生成回答
            String answer = generateAnswer(question, context);

            // 4. 更新论文使用次数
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

    /**
     * 代码改进RAG
     *
     * @param code 用户代码
     * @param goal 改进目标
     * @return 改进结果
     */
    public CodeImprovementResult improveCode(String code, String goal) {
        try {
            log.info("代码改进RAG: goal={}", goal);

            // 1. 检索相关论文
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

            // 2. 构建上下文并生成代码
            String context = papers.stream()
                    .map(p -> String.format("""
                        论文: %s
                        方法: %s
                        描述: %s
                        """, p.getTitle(), p.getMethodName(), p.getMethodDescription()))
                    .collect(Collectors.joining("\n"));

            String prompt = String.format("""
                你是一个深度学习代码改进专家。请根据参考论文改进以下代码。

                【参考论文】
                %s

                【改进目标】
                %s

                【当前代码】
                ```python
                %s
                ```

                【要求】
                1. 仔细分析原始代码的结构和接口
                2. 将论文方法集成到原始代码中
                3. 保持原有的类名、函数名和接口签名不变
                4. 确保代码的输入输出格式保持兼容
                5. 只修改必要的部分，不要改变整体结构
                6. 添加必要的注释说明修改的地方

                请以以下格式返回：
                ```python
                [修改后的完整代码]
                ```

                ====
                修改说明:
                1. [修改点1说明]
                2. [修改点2说明]
                ...
                """, context, goal, code);

            String result = chatLanguageModel.generate(prompt);

            // 解析生成的代码和说明
            String improvedCode = extractCode(result);
            String explanation = extractExplanation(result);

            // 更新论文使用次数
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

    /**
     * 获取论文相关问答
     *
     * @param paperId   论文ID
     * @param question  关于论文的问题
     * @return 回答
     */
    public String askAboutPaper(Long paperId, String question) {
        try {
            // 这里可以添加论文特定的上下文
            String prompt = String.format("""
                关于以下论文，请回答问题：%s

                注意：基于论文内容给出专业、准确的回答。
                """, question);

            return chatLanguageModel.generate(prompt);

        } catch (Exception e) {
            log.error("论文问答失败: paperId={}", paperId, e);
            throw new RuntimeException("论文问答失败: " + e.getMessage());
        }
    }

    /**
     * 构建上下文
     */
    private String buildContext(List<SupabaseVectorSearchService.PaperSearchResult> papers) {
        StringBuilder context = new StringBuilder();
        for (int i = 0; i < papers.size(); i++) {
            SupabaseVectorSearchService.PaperSearchResult paper = papers.get(i);
            context.append(String.format("""
                【参考论文%d】
                标题: %s
                方法: %s
                描述: %s
                类别: %s
                创新点: %s
                相似度: %.2f

                """, i + 1,
                    paper.getTitle(),
                    paper.getMethodName(),
                    paper.getMethodDescription(),
                    paper.getMethodCategory(),
                    paper.getKeyInnovations(),
                    paper.getSimilarity()
            ));
        }
        return context.toString();
    }

    /**
     * LLM生成回答
     */
    private String generateAnswer(String question, String context) {
        String prompt = String.format("""
            你是一个专业的深度学习研究助手。请基于以下参考论文内容回答用户问题。

            【参考论文】
            %s

            【用户问题】
            %s

            【回答要求】
            1. 基于参考论文内容回答
            2. 如果参考论文中没有相关信息，明确说明
            3. 回答要专业、准确、有条理
            4. 必要时引用具体的论文和方法
            """, context, question);

        return chatLanguageModel.generate(prompt);
    }

    /**
     * 提取代码
     */
    private String extractCode(String result) {
        int codeStart = result.indexOf("```python");
        if (codeStart >= 0) {
            codeStart = result.indexOf("\n", codeStart) + 1;
            int codeEnd = result.indexOf("```", codeStart);
            if (codeEnd > codeStart) {
                return result.substring(codeStart, codeEnd).trim();
            }
        }
        // 尝试查找普通代码块
        codeStart = result.indexOf("```");
        if (codeStart >= 0) {
            codeStart = result.indexOf("\n", codeStart) + 1;
            int codeEnd = result.indexOf("```", codeStart);
            if (codeEnd > codeStart) {
                return result.substring(codeStart, codeEnd).trim();
            }
        }
        return null;
    }

    /**
     * 提取说明
     */
    private String extractExplanation(String result) {
        int explanationStart = result.indexOf("====");
        if (explanationStart >= 0) {
            return result.substring(explanationStart + 5).trim();
        }
        return "";
    }

    /**
     * RAG响应
     */
    @Data
    @Builder
    public static class RAGResponse {
        /**
         * 用户问题
         */
        private String question;

        /**
         * AI回答
         */
        private String answer;

        /**
         * 参考论文列表
         */
        private List<SupabaseVectorSearchService.PaperSearchResult> sources;
    }

    /**
     * 代码改进结果
     */
    @Data
    @Builder
    public static class CodeImprovementResult {
        /**
         * 原始代码
         */
        private String originalCode;

        /**
         * 改进后的代码
         */
        private String improvedCode;

        /**
         * 修改说明
         */
        private String explanation;

        /**
         * 参考论文列表
         */
        private List<SupabaseVectorSearchService.PaperSearchResult> referencePapers;
    }
}
