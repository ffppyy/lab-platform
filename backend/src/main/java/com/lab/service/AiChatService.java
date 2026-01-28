package com.lab.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.dto.ChatMessageDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * AI聊天服务
 * 支持火山引擎(DeepSeek)和智谱AI
 */
@Slf4j
@Service
public class AiChatService {

    @Value("${ai.provider:volcengine}")
    private String provider;

    // 火山引擎配置
    @Value("${ai.volcengine.api-key:}")
    private String volcApiKey;

    @Value("${ai.volcengine.api-url:https://ark.cn-beijing.volces.com/api/v3/chat/completions}")
    private String volcApiUrl;

    @Value("${ai.volcengine.model:deepseek-r1-250120}")
    private String volcModel;

    // 智谱AI配置
    @Value("${ai.zhipu.api-key:}")
    private String zhipuApiKey;

    @Value("${ai.zhipu.api-url:https://open.bigmodel.cn/api/paas/v4/chat/completions}")
    private String zhipuApiUrl;

    @Value("${ai.zhipu.model:glm-4.7}")
    private String zhipuModel;

    private final ExecutorService executorService = Executors.newCachedThreadPool();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 获取当前使用的配置
     */
    private String getApiKey() {
        return "volcengine".equals(provider) ? volcApiKey : zhipuApiKey;
    }

    private String getApiUrl() {
        return "volcengine".equals(provider) ? volcApiUrl : zhipuApiUrl;
    }

    private String getModel() {
        return "volcengine".equals(provider) ? volcModel : zhipuModel;
    }

    /**
     * 流式聊天
     */
    public SseEmitter streamChat(List<ChatMessageDTO> messages) {
        log.info("开始流式聊天，提供商: {}, 模型: {}, 消息数量: {}", provider, getModel(), messages.size());

        SseEmitter emitter = new SseEmitter(5 * 60 * 1000L);

        executorService.execute(() -> {
            HttpURLConnection connection = null;
            BufferedReader reader = null;

            try {
                // 过滤掉空消息
                List<Map<String, String>> messageList = messages.stream()
                        .filter(msg -> msg != null && msg.getContent() != null && !msg.getContent().isEmpty())
                        .map(msg -> {
                            Map<String, String> m = new HashMap<>();
                            m.put("role", msg.getRole() != null ? msg.getRole() : "user");
                            m.put("content", msg.getContent());
                            return m;
                        })
                        .collect(Collectors.toList());

                if (messageList.isEmpty()) {
                    log.warn("消息列表为空");
                    emitter.send(SseEmitter.event().data("请输入消息内容"));
                    emitter.complete();
                    return;
                }

                // 构建请求体
                Map<String, Object> requestBody = new HashMap<>();
                requestBody.put("model", getModel());
                requestBody.put("stream", true);
                requestBody.put("temperature", 0.7);
                requestBody.put("max_tokens", 2048);
                requestBody.put("messages", messageList);

                String jsonBody = objectMapper.writeValueAsString(requestBody);
                log.info("发送到AI: {}", jsonBody);

                // 创建连接
                URL url = new URL(getApiUrl());
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setRequestProperty("Authorization", "Bearer " + getApiKey());
                connection.setDoOutput(true);
                connection.setConnectTimeout(30000);
                connection.setReadTimeout(300000);

                // 发送请求
                try (OutputStream os = connection.getOutputStream()) {
                    byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                // 检查响应状态
                int responseCode = connection.getResponseCode();
                log.info("AI响应状态码: {}", responseCode);

                if (responseCode != 200) {
                    String errorMessage = "";
                    if (connection.getErrorStream() != null) {
                        errorMessage = new BufferedReader(
                                new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8))
                                .lines()
                                .collect(Collectors.joining("\n"));
                    }
                    log.error("AI调用失败: {} - {}", responseCode, errorMessage);
                    emitter.send(SseEmitter.event().data("AI服务暂时不可用: " + errorMessage));
                    emitter.complete();
                    return;
                }

                log.info("AI连接成功，开始读取流式响应");

                // 读取流式响应
                reader = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));

                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty()) {
                        continue;
                    }

                    if (line.startsWith("data: ")) {
                        String data = line.substring(6).trim();

                        if ("[DONE]".equals(data)) {
                            emitter.send(SseEmitter.event().name("done").data("[DONE]"));
                            break;
                        }

                        try {
                            JsonNode jsonNode = objectMapper.readTree(data);
                            JsonNode choices = jsonNode.get("choices");

                            if (choices != null && choices.isArray() && choices.size() > 0) {
                                JsonNode delta = choices.get(0).get("delta");
                                if (delta != null && delta.has("content")) {
                                    String content = delta.get("content").asText();
                                    if (content != null && !content.isEmpty()) {
                                        emitter.send(SseEmitter.event().data(content));
                                    }
                                }
                            }
                        } catch (Exception e) {
                            log.warn("解析chunk失败: {}", data);
                        }
                    }
                }

                emitter.complete();

            } catch (Exception e) {
                log.error("流式聊天失败", e);
                try {
                    emitter.send(SseEmitter.event().data("服务异常: " + e.getMessage()));
                } catch (IOException ex) {
                    log.error("发送错误消息失败", ex);
                }
                emitter.completeWithError(e);
            } finally {
                if (reader != null) {
                    try {
                        reader.close();
                    } catch (IOException e) {
                        log.error("关闭reader失败", e);
                    }
                }
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });

        emitter.onTimeout(() -> {
            log.warn("SSE连接超时");
            emitter.complete();
        });

        emitter.onError(e -> log.error("SSE错误", e));

        return emitter;
    }

    /**
     * 非流式聊天（备用）
     */
    public String chat(List<ChatMessageDTO> messages) {
        HttpURLConnection connection = null;

        try {
            List<Map<String, String>> messageList = messages.stream()
                    .filter(msg -> msg != null && msg.getContent() != null && !msg.getContent().isEmpty())
                    .map(msg -> {
                        Map<String, String> m = new HashMap<>();
                        m.put("role", msg.getRole() != null ? msg.getRole() : "user");
                        m.put("content", msg.getContent());
                        return m;
                    })
                    .collect(Collectors.toList());

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", getModel());
            requestBody.put("stream", false);
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 2048);
            requestBody.put("messages", messageList);

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            URL url = new URL(getApiUrl());
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + getApiKey());
            connection.setDoOutput(true);
            connection.setConnectTimeout(30000);
            connection.setReadTimeout(120000);

            try (OutputStream os = connection.getOutputStream()) {
                byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = connection.getResponseCode();
            if (responseCode == 200) {
                String response = new BufferedReader(
                        new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))
                        .lines()
                        .collect(Collectors.joining("\n"));

                JsonNode jsonNode = objectMapper.readTree(response);
                JsonNode choices = jsonNode.get("choices");

                if (choices != null && choices.isArray() && choices.size() > 0) {
                    JsonNode message = choices.get(0).get("message");
                    if (message != null && message.has("content")) {
                        return message.get("content").asText();
                    }
                }
            } else {
                log.error("API error: {}", responseCode);
            }

            return "抱歉，我暂时无法回答您的问题。";
        } catch (Exception e) {
            log.error("聊天失败", e);
            return "服务异常，请稍后重试。";
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
