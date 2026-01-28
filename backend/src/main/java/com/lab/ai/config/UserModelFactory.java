package com.lab.ai.config;

import com.lab.ai.service.UserModelConfigService;
import com.lab.entity.UserModelConfig;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 用户模型工厂
 * 用于根据用户配置动态创建 LLM 模型实例
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserModelFactory {

    private final UserModelConfigService configService;
    private final LLMConfig.LLMProperties defaultProperties;

    /**
     * 为用户创建 ChatLanguageModel
     * 如果用户有自定义配置且启用，则使用用户配置；否则使用默认配置
     *
     * @param userId 用户ID
     * @return ChatLanguageModel 实例
     */
    public ChatLanguageModel createChatModelForUser(Long userId) {
        if (userId != null && configService.isUserConfigEnabled(userId)) {
            UserModelConfig userConfig = configService.getByUserId(userId);
            if (userConfig != null) {
                return createModelFromUserConfig(userConfig);
            }
        }

        // 使用默认配置
        return createDefaultModel();
    }

    /**
     * 为用户创建 StreamingChatLanguageModel
     * 如果用户有自定义配置且启用，则使用用户配置；否则使用默认配置
     *
     * @param userId 用户ID
     * @return StreamingChatLanguageModel 实例的配置参数
     */
    public ModelConfig createStreamingModelConfigForUser(Long userId) {
        if (userId != null && configService.isUserConfigEnabled(userId)) {
            UserModelConfig userConfig = configService.getByUserId(userId);
            if (userConfig != null) {
                return createModelConfigFromUserConfig(userConfig);
            }
        }

        // 使用默认配置
        return createDefaultModelConfig();
    }

    /**
     * 根据用户配置创建模型
     */
    private ChatLanguageModel createModelFromUserConfig(UserModelConfig config) {
        String apiKey = configService.decryptApiKey(config.getApiKey());
        String baseUrl = getBaseUrl(config);

        log.debug("为用户 {} 创建自定义模型: provider={}, model={}",
                config.getUserId(), config.getProvider(), config.getModelName());

        return OpenAiChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .modelName(config.getModelName())
                .temperature(config.getTemperature() != null
                        ? config.getTemperature().doubleValue()
                        : 0.7)
                .maxTokens(config.getMaxTokens() != null ? config.getMaxTokens() : 8192)
                .timeout(Duration.ofSeconds(300))
                .build();
    }

    /**
     * 根据用户配置创建模型配置
     */
    private ModelConfig createModelConfigFromUserConfig(UserModelConfig config) {
        String apiKey = configService.decryptApiKey(config.getApiKey());
        String baseUrl = getBaseUrl(config);

        return new ModelConfig(
                baseUrl,
                apiKey,
                config.getModelName(),
                config.getTemperature() != null
                        ? config.getTemperature().doubleValue()
                        : 0.7,
                config.getMaxTokens() != null ? config.getMaxTokens() : 8192
        );
    }

    /**
     * 创建默认模型
     */
    private ChatLanguageModel createDefaultModel() {
        return OpenAiChatModel.builder()
                .baseUrl(defaultProperties.getBaseUrl())
                .apiKey(defaultProperties.getApiKey())
                .modelName(defaultProperties.getModel())
                .temperature(defaultProperties.getTemperature())
                .maxTokens(defaultProperties.getMaxTokens())
                .timeout(Duration.ofSeconds(defaultProperties.getTimeout()))
                .build();
    }

    /**
     * 创建默认模型配置
     */
    private ModelConfig createDefaultModelConfig() {
        return new ModelConfig(
                defaultProperties.getBaseUrl(),
                defaultProperties.getApiKey(),
                defaultProperties.getModel(),
                defaultProperties.getTemperature(),
                defaultProperties.getMaxTokens()
        );
    }

    /**
     * 获取基础URL
     */
    private String getBaseUrl(UserModelConfig config) {
        if (config.getBaseUrl() != null && !config.getBaseUrl().isEmpty()) {
            return config.getBaseUrl();
        }

        return switch (config.getProvider()) {
            case "zhipu" -> "https://open.bigmodel.cn/api/paas/v4";
            case "qianfan" -> "https://dashscope.aliyuncs.com/compatible-mode/v1";
            case "deepseek" -> "https://api.deepseek.com";
            case "doubao" -> "https://ark.cn-beijing.volces.com/api/v3";
            default -> "https://open.bigmodel.cn/api/paas/v4";
        };
    }

    /**
     * 模型配置数据类
     */
    public record ModelConfig(
            String baseUrl,
            String apiKey,
            String modelName,
            double temperature,
            int maxTokens
    ) {}
}
