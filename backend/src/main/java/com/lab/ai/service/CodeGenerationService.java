package com.lab.ai.service;

import com.lab.ai.config.LLMConfig;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 代码生成服务
 * 使用AI根据论文方法生成改进的代码
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CodeGenerationService {

    private final ChatLanguageModel chatLanguageModel;
    private final LLMConfig.LLMProperties llmProperties;

    /**
     * 根据论文方法生成改进代码
     *
     * @param originalCode    原始代码
     * @param methodDesc      方法描述
     * @param paperTitle      论文标题
     * @param improvementType 改进类型
     * @return 生成的代码
     */
    public CodeGenerationResult generateCode(String originalCode,
                                              String methodDesc,
                                              String paperTitle,
                                              String improvementType) {

        String prompt = buildCodeGenerationPrompt(originalCode, methodDesc, paperTitle, improvementType);

        try {
            String result = chatLanguageModel.generate(prompt);

            return parseGeneratedCode(result, originalCode);

        } catch (Exception e) {
            log.error("代码生成失败", e);
            return CodeGenerationResult.builder()
                    .success(false)
                    .error(e.getMessage())
                    .build();
        }
    }

    /**
     * 构建代码生成提示词
     */
    private String buildCodeGenerationPrompt(String originalCode, String methodDesc, String paperTitle, String improvementType) {
        return """
                你是一个深度学习代码生成专家。请根据论文方法改进以下代码。

                【参考论文】
                标题: %s

                【论文方法描述】
                %s

                【改进类型】
                %s

                【原始代码】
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

                注意：
                - 只返回Python代码块和修改说明，不要包含其他内容
                - 确保代码语法正确，可以直接运行
                """.formatted(
                paperTitle,
                methodDesc,
                improvementType,
                originalCode
        );
    }

    /**
     * 解析生成的代码
     */
    private CodeGenerationResult parseGeneratedCode(String result, String originalCode) {
        try {
            // 提取Python代码块
            String generatedCode = null;
            String explanation = "";

            // 查找代码块
            int codeStart = result.indexOf("```python");
            if (codeStart >= 0) {
                codeStart = result.indexOf("\n", codeStart) + 1;
                int codeEnd = result.indexOf("```", codeStart);
                if (codeEnd > codeStart) {
                    generatedCode = result.substring(codeStart, codeEnd).trim();
                }
            } else {
                // 尝试查找普通代码块
                codeStart = result.indexOf("```");
                if (codeStart >= 0) {
                    codeStart = result.indexOf("\n", codeStart) + 1;
                    int codeEnd = result.indexOf("```", codeStart);
                    if (codeEnd > codeStart) {
                        generatedCode = result.substring(codeStart, codeEnd).trim();
                    }
                }
            }

            // 提取修改说明
            int explanationStart = result.indexOf("====");
            if (explanationStart >= 0) {
                explanation = result.substring(explanationStart + 5).trim();
            }

            if (generatedCode == null || generatedCode.isEmpty()) {
                return CodeGenerationResult.builder()
                        .success(false)
                        .error("未能提取生成的代码")
                        .rawResult(result)
                        .build();
            }

            return CodeGenerationResult.builder()
                    .success(true)
                    .generatedCode(generatedCode)
                    .explanation(explanation)
                    .rawResult(result)
                    .changes(calculateChanges(originalCode, generatedCode))
                    .build();

        } catch (Exception e) {
            log.error("解析生成代码失败: {}", result, e);
            return CodeGenerationResult.builder()
                    .success(false)
                    .error("解析失败: " + e.getMessage())
                    .rawResult(result)
                    .build();
        }
    }

    /**
     * 计算代码变更（简单统计）
     */
    private List<CodeChange> calculateChanges(String original, String generated) {
        // 简化实现：统计行数变化
        int originalLines = original.split("\n").length;
        int generatedLines = generated.split("\n").length;

        return List.of(
                CodeChange.builder()
                        .type("summary")
                        .description(String.format("原始代码: %d 行 → 改进代码: %d 行",
                                originalLines, generatedLines))
                        .build()
        );
    }

    /**
     * 流式生成代码
     */
    public void streamGenerateCode(String originalCode,
                                    String methodDesc,
                                    String paperTitle,
                                    StreamCallback callback) {

        String prompt = buildCodeGenerationPrompt(originalCode, methodDesc, paperTitle, "architecture");

        // 这里可以后续扩展为流式输出
        try {
            String result = chatLanguageModel.generate(prompt);
            callback.onMessage(result);
            callback.onComplete();
        } catch (Exception e) {
            callback.onError(e);
        }
    }

    /**
     * 代码生成结果
     */
    @Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class CodeGenerationResult {
        /**
         * 是否成功
         */
        private Boolean success;

        /**
         * 生成的代码
         */
        private String generatedCode;

        /**
         * 修改说明
         */
        private String explanation;

        /**
         * 变更列表
         */
        private List<CodeChange> changes;

        /**
         * 原始返回结果
         */
        private String rawResult;

        /**
         * 错误信息
         */
        private String error;

        /**
         * 参考论文
         */
        private String referencePaper;
    }

    /**
     * 代码变更
     */
    @Data
    @lombok.Builder
    public static class CodeChange {
        private String type;
        private String description;
        private String filePath;
        private Integer startLine;
        private Integer endLine;
    }

    /**
     * 流式回调接口
     */
    public interface StreamCallback {
        void onMessage(String message);

        void onComplete();

        void onError(Throwable error);
    }
}
