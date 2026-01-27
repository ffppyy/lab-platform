package com.lab.ai.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * LLM配置类
 * 支持多种LLM提供商：智谱AI、通义千问、DeepSeek、OpenAI等
 */
@Configuration
public class LLMConfig {

    /**
     * LLM配置属性
     * 基于智谱AI GLM-4.6 文档
     */
    @Data
    @ConfigurationProperties(prefix = "ai.llm")
    public static class LLMProperties {
        /**
         * LLM提供商: zhipu, qianfan, deepseek, openai
         */
        private String provider = "zhipu";

        /**
         * API密钥
         */
        private String apiKey;

        /**
         * API基础URL (默认使用智谱AI)
         */
        private String baseUrl;

        /**
         * 模型名称
         * GLM-4.6: 总参数量355B，激活参数32B
         * 上下文窗口: 200K tokens
         */
        private String model = "glm-4.6";

        /**
         * 温度参数 (0-2)
         * 控制输出的随机性
         */
        private Double temperature = 0.7;

        /**
         * 最大Token数
         * GLM-4.6 支持最大 65536 tokens
         */
        private Integer maxTokens = 65536;

        /**
         * 超时时间(秒)
         */
        private Integer timeout = 300;

        /**
         * Embedding模型名称
         * 智谱AI Embedding-3: 1024维
         */
        private String embeddingModel = "embedding-3";

        /**
         * 是否启用流式输出
         */
        private Boolean streaming = false;

        /**
         * 是否启用深度思考模式 (thinking)
         * GLM-4.6 新特性：增强推理能力
         */
        private Boolean thinkingEnabled = false;
    }

    /**
     * 创建LLM属性Bean
     */
    @Bean
    @ConfigurationProperties(prefix = "ai.llm")
    public LLMProperties llmProperties() {
        return new LLMProperties();
    }

    /**
     * 创建ChatLanguageModel Bean
     * 用于对话和代码生成（同步模式）
     */
    @Bean
    public ChatLanguageModel chatLanguageModel(LLMProperties properties) {
        String baseUrl = getBaseUrl(properties);

        return OpenAiChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(properties.getApiKey())
                .modelName(properties.getModel())
                .temperature(properties.getTemperature())
                .maxTokens(properties.getMaxTokens())
                .timeout(Duration.ofSeconds(properties.getTimeout()))
                .build();
    }

    /**
     * 创建StreamingChatLanguageModel Bean
     * 用于流式输出
     */
    @Bean
    public StreamingChatLanguageModel streamingChatLanguageModel(LLMProperties properties) {
        String baseUrl = getBaseUrl(properties);

        return OpenAiStreamingChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(properties.getApiKey())
                .modelName(properties.getModel())
                .temperature(properties.getTemperature())
                .maxTokens(properties.getMaxTokens())
                .timeout(Duration.ofSeconds(properties.getTimeout()))
                .build();
    }

    /**
     * 创建EmbeddingModel Bean
     * 用于文本向量化
     */
    @Bean
    public EmbeddingModel embeddingModel(LLMProperties properties) {
        String baseUrl = getEmbeddingBaseUrl(properties);

        return OpenAiEmbeddingModel.builder()
                .baseUrl(baseUrl)
                .apiKey(properties.getApiKey())
                .modelName(properties.getEmbeddingModel())
                .timeout(Duration.ofSeconds(60))
                .build();
    }

    /**
     * 获取LLM API基础URL
     */
    private String getBaseUrl(LLMProperties properties) {
        if (properties.getBaseUrl() != null && !properties.getBaseUrl().isEmpty()) {
            return properties.getBaseUrl();
        }

        return switch (properties.getProvider()) {
            case "zhipu" -> "https://open.bigmodel.cn/api/paas/v4";
            case "qianfan" -> "https://dashscope.aliyuncs.com/compatible-mode/v1";
            case "deepseek" -> "https://api.deepseek.com";
            case "openai" -> "https://api.openai.com/v1";
            default -> "https://open.bigmodel.cn/api/paas/v4";
        };
    }

    /**
     * 获取Embedding API基础URL
     */
    private String getEmbeddingBaseUrl(LLMProperties properties) {
        if (properties.getBaseUrl() != null && !properties.getBaseUrl().isEmpty()) {
            return properties.getBaseUrl();
        }

        return switch (properties.getProvider()) {
            case "zhipu" -> "https://open.bigmodel.cn/api/paas/v4";
            case "qianfan" -> "https://dashscope.aliyuncs.com/compatible-mode/v1";
            case "deepseek" -> "https://api.deepseek.com";
            case "openai" -> "https://api.openai.com/v1";
            default -> "https://open.bigmodel.cn/api/paas/v4";
        };
    }
}
