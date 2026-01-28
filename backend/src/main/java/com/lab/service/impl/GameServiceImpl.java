package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.entity.Game;
import com.lab.entity.UserGameWant;
import com.lab.mapper.GameMapper;
import com.lab.mapper.UserGameWantMapper;
import com.lab.service.GameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class GameServiceImpl extends ServiceImpl<GameMapper, Game> implements GameService {

    private final GameMapper gameMapper;
    private final UserGameWantMapper userGameWantMapper;
    private final ObjectMapper objectMapper;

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

    private String getApiKey() {
        return "volcengine".equals(provider) ? volcApiKey : zhipuApiKey;
    }

    private String getApiUrl() {
        return "volcengine".equals(provider) ? volcApiUrl : zhipuApiUrl;
    }

    private String getModel() {
        return "volcengine".equals(provider) ? volcModel : zhipuModel;
    }

    @Override
    public IPage<Game> getGamePage(String type, Integer ownedByLab, String keyword, Integer pageNum, Integer pageSize) {
        Page<Game> page = new Page<>(pageNum, pageSize);
        return gameMapper.selectGamePage(page, type, ownedByLab, keyword);
    }

    @Override
    public Game getGameDetail(Long id) {
        return gameMapper.selectGameDetail(id);
    }

    @Override
    @Transactional
    public boolean toggleWantPlay(Long gameId, Long userId) {
        LambdaQueryWrapper<UserGameWant> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserGameWant::getGameId, gameId).eq(UserGameWant::getUserId, userId);
        UserGameWant existing = userGameWantMapper.selectOne(wrapper);

        if (existing != null) {
            userGameWantMapper.deleteById(existing.getId());
            gameMapper.decrementWantPlayCount(gameId);
            return false;
        } else {
            UserGameWant want = new UserGameWant();
            want.setGameId(gameId);
            want.setUserId(userId);
            userGameWantMapper.insert(want);
            gameMapper.incrementWantPlayCount(gameId);
            return true;
        }
    }

    @Override
    public boolean isUserWantPlay(Long gameId, Long userId) {
        if (userId == null) return false;
        LambdaQueryWrapper<UserGameWant> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserGameWant::getGameId, gameId).eq(UserGameWant::getUserId, userId);
        return userGameWantMapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<Map<String, Object>> getWantPlayUsers(Long gameId) {
        return gameMapper.selectWantPlayUsers(gameId);
    }

    @Override
    public Game generateGameInfoByAI(String gameName, String gameType) {
        String apiKey = getApiKey();
        if (apiKey == null || apiKey.isEmpty()) {
            log.warn("AI API Key未配置");
            return createBasicGame(gameName, gameType);
        }

        try {
            String prompt = buildPrompt(gameName, gameType);
            String response = callAI(prompt);
            return parseResponse(response, gameName, gameType);
        } catch (Exception e) {
            log.error("AI生成游戏信息失败", e);
            return createBasicGame(gameName, gameType);
        }
    }

    private String buildPrompt(String gameName, String gameType) {
        String typeDesc = switch (gameType) {
            case "board" -> "桌游";
            case "mobile" -> "手游";
            case "pc" -> "电脑游戏";
            case "console" -> "主机游戏";
            default -> "游戏";
        };

        return String.format("""
            请提供游戏"%s"（%s）的信息，用JSON返回：
            {"description":"简介100字","minPlayers":数字,"maxPlayers":数字,"playTime":"时长","difficulty":"easy/medium/hard","platform":"平台","tags":"标签逗号分隔"}
            只返回JSON，不要返回其他内容。
            """, gameName, typeDesc);
    }

    private String callAI(String prompt) throws Exception {
        java.net.URL url = new java.net.URL(getApiUrl());
        java.net.HttpURLConnection connection = (java.net.HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Authorization", "Bearer " + getApiKey());
        connection.setDoOutput(true);
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(60000);

        Map<String, Object> body = new HashMap<>();
        body.put("model", getModel());
        body.put("stream", false);
        body.put("temperature", 0.7);
        body.put("max_tokens", 1024);
        body.put("messages", List.of(Map.of("role", "user", "content", prompt)));

        String jsonBody = objectMapper.writeValueAsString(body);
        log.info("AI请求: {}", jsonBody);

        try (java.io.OutputStream os = connection.getOutputStream()) {
            byte[] input = jsonBody.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int responseCode = connection.getResponseCode();
        log.info("AI响应状态码: {}", responseCode);

        if (responseCode == 200) {
            try (java.io.BufferedReader reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(connection.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                return reader.lines().collect(java.util.stream.Collectors.joining("\n"));
            }
        } else {
            String errorMsg = "";
            if (connection.getErrorStream() != null) {
                try (java.io.BufferedReader reader = new java.io.BufferedReader(
                        new java.io.InputStreamReader(connection.getErrorStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                    errorMsg = reader.lines().collect(java.util.stream.Collectors.joining("\n"));
                }
            }
            log.error("AI调用失败: {} - {}", responseCode, errorMsg);
            throw new RuntimeException("AI调用失败: " + responseCode);
        }
    }

    private Game parseResponse(String response, String gameName, String gameType) {
        try {
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText();
            log.info("AI返回内容: {}", content);

            // 提取JSON部分
            int start = content.indexOf("{");
            int end = content.lastIndexOf("}") + 1;
            if (start >= 0 && end > start) content = content.substring(start, end);

            JsonNode info = objectMapper.readTree(content);
            Game game = new Game();
            game.setName(gameName);
            game.setType(gameType);
            game.setDescription(info.path("description").asText(""));
            game.setMinPlayers(info.path("minPlayers").asInt(1));
            game.setMaxPlayers(info.has("maxPlayers") && !info.path("maxPlayers").isNull() ? info.path("maxPlayers").asInt() : null);
            game.setPlayTime(info.path("playTime").asText(""));
            game.setDifficulty(info.path("difficulty").asText("medium"));
            game.setPlatform(info.path("platform").asText(""));
            game.setTags(info.path("tags").asText(""));
            return game;
        } catch (Exception e) {
            log.error("解析AI响应失败", e);
            return createBasicGame(gameName, gameType);
        }
    }

    private Game createBasicGame(String gameName, String gameType) {
        Game game = new Game();
        game.setName(gameName);
        game.setType(gameType);
        game.setMinPlayers(1);
        game.setDifficulty("medium");
        return game;
    }
}
