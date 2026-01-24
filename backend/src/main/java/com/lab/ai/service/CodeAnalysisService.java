package com.lab.ai.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.lab.ai.config.LLMConfig;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 代码分析服务
 * 使用AI分析Python代码，识别模型结构、任务类型等
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CodeAnalysisService {

    private final ChatLanguageModel chatLanguageModel;

    /**
     * 分析Python代码
     *
     * @param code Python代码内容
     * @return 分析结果
     */
    public CodeAnalysisResult analyzeCode(String code) {
        String prompt = buildAnalysisPrompt(code);

        try {
            String result = chatLanguageModel.generate(prompt);
            return parseResult(result);
        } catch (Exception e) {
            log.error("代码分析失败", e);
            // 返回默认结果
            return CodeAnalysisResult.builder()
                    .success(false)
                    .error(e.getMessage())
                    .build();
        }
    }

    /**
     * 分析指定文件路径的代码
     *
     * @param code     代码内容
     * @param filePath 文件路径
     * @return 分析结果
     */
    public CodeAnalysisResult analyzeCode(String code, String filePath) {
        CodeAnalysisResult result = analyzeCode(code);
        result.setFilePath(filePath);
        return result;
    }

    /**
     * 构建分析提示词
     */
    private String buildAnalysisPrompt(String code) {
        return """
                你是一个专业的深度学习代码分析专家。请分析以下Python代码，提取关键信息。

                【代码】
                ```python
                %s
                ```

                请以JSON格式返回以下信息：
                {
                    "modelType": "模型类型，如：ResNet, VGG, Transformer, BERT, GPT, YOLO, SSD等",
                    "taskType": "任务类型，如：classification(分类), detection(检测), segmentation(分割), nlp(自然语言处理), other(其他)",
                    "framework": "使用的框架，如：PyTorch, TensorFlow, Keras, JAX等",
                    "modelName": "具体的模型名称或类名",
                    "inputShape": "输入形状描述，如：[batch_size, channels, height, width]或[B, seq_len]",
                    "hasTrainingCode": 是否包含训练逻辑(true/false),
                    "components": ["组件1", "组件2", ...],
                    "summary": "代码功能简述（50字以内）"
                }

                注意：
                1. 如果无法确定某些信息，请用"unknown"表示
                2. components数组列出主要的网络组件，如：Conv2d, Linear, Attention, LSTM等
                3. 只返回JSON，不要包含其他内容
                """.formatted(code.length() > 8000 ? code.substring(0, 8000) : code);
    }

    /**
     * 解析AI返回结果
     */
    private CodeAnalysisResult parseResult(String result) {
        try {
            // 提取JSON
            String jsonContent = result;
            int jsonStart = result.indexOf("{");
            int jsonEnd = result.lastIndexOf("}");

            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                jsonContent = result.substring(jsonStart, jsonEnd + 1);
            }

            JSONObject json = JSON.parseObject(jsonContent);

            return CodeAnalysisResult.builder()
                    .success(true)
                    .modelType(json.getString("modelType"))
                    .taskType(json.getString("taskType"))
                    .framework(json.getString("framework"))
                    .modelName(json.getString("modelName"))
                    .inputShape(json.getString("inputShape"))
                    .hasTrainingCode(json.getBooleanValue("hasTrainingCode"))
                    .components(json.getJSONArray("components").toJavaList(String.class))
                    .summary(json.getString("summary"))
                    .build();

        } catch (Exception e) {
            log.error("解析代码分析结果失败: {}", result, e);
            return CodeAnalysisResult.builder()
                    .success(false)
                    .error("解析失败: " + e.getMessage())
                    .build();
        }
    }

    /**
     * 代码分析结果
     */
    @Data
    @lombok.Builder
    public static class CodeAnalysisResult {
        /**
         * 是否成功
         */
        private Boolean success;

        /**
         * 模型类型 (如: ResNet, Transformer)
         */
        private String modelType;

        /**
         * 任务类型 (如: classification, detection)
         */
        private String taskType;

        /**
         * 框架 (如: PyTorch, TensorFlow)
         */
        private String framework;

        /**
         * 具体模型名称/类名
         */
        private String modelName;

        /**
         * 输入形状
         */
        private String inputShape;

        /**
         * 是否包含训练代码
         */
        private Boolean hasTrainingCode;

        /**
         * 主要组件列表
         */
        private java.util.List<String> components;

        /**
         * 代码功能简述
         */
        private String summary;

        /**
         * 文件路径
         */
        private String filePath;

        /**
         * 错误信息
         */
        private String error;
    }

    /**
     * 获取改进建议
     */
    public ImprovementSuggestion getSuggestion(String code, CodeAnalysisResult analysis) {
        String prompt = """
                你是一个深度学习模型改进专家。根据以下代码分析结果，提供改进建议。

                【当前代码信息】
                模型类型: %s
                任务类型: %s
                框架: %s
                主要组件: %s

                【可选的改进方向】
                1. architecture - 架构改进（如：加深网络、添加注意力机制）
                2. attention - 注意力机制（如：Self-Attention, Cross-Attention）
                3. loss - 损失函数改进（如：Focal Loss, Label Smoothing）
                4. regularization - 正则化技术（如：Dropout, BatchNorm优化）
                5. training - 训练技巧（如：学习率调度、数据增强）

                请以JSON格式返回改进建议：
                {
                    "recommendedCategory": "最推荐的改进类别",
                    "reason": "推荐理由（100字以内）",
                    "specificMethods": ["方法1", "方法2", "方法3"],
                    "expectedImprovement": "预期改进效果"
                }

                只返回JSON，不要包含其他内容。
                """.formatted(
                analysis.getModelType(),
                analysis.getTaskType(),
                analysis.getFramework(),
                String.join(", ", analysis.getComponents())
        );

        try {
            String result = chatLanguageModel.generate(prompt);

            String jsonContent = result;
            int jsonStart = result.indexOf("{");
            int jsonEnd = result.lastIndexOf("}");

            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                jsonContent = result.substring(jsonStart, jsonEnd + 1);
            }

            JSONObject json = JSON.parseObject(jsonContent);

            ImprovementSuggestion suggestion = new ImprovementSuggestion();
            suggestion.setRecommendedCategory(json.getString("recommendedCategory"));
            suggestion.setReason(json.getString("reason"));
            suggestion.setSpecificMethods(json.getJSONArray("specificMethods").toJavaList(String.class));
            suggestion.setExpectedImprovement(json.getString("expectedImprovement"));

            return suggestion;

        } catch (Exception e) {
            log.error("获取改进建议失败", e);
            return null;
        }
    }

    /**
     * 改进建议
     */
    @Data
    public static class ImprovementSuggestion {
        private String recommendedCategory;
        private String reason;
        private java.util.List<String> specificMethods;
        private String expectedImprovement;
    }
}
