package com.lab.game;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.dto.SnowballMessage;
import com.lab.entity.SnowballStats;
import com.lab.service.SnowballStatsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 打雪仗 WebSocket 处理器
 *
 * @author lab
 */
@Slf4j
@Component
public class SnowballWebSocketHandler extends TextWebSocketHandler {

    @Resource
    private SnowballMatchManager matchManager;

    @Resource
    private SnowballStatsService statsService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // 记录每个玩家的游戏数据（用于统计）
    private final Map<Long, PlayerGameData> playerGameDataMap = new java.util.concurrent.ConcurrentHashMap<>();

    // Session -> UserId 映射（用于连接关闭时清理）
    private final Map<String, Long> sessionUserMap = new java.util.concurrent.ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket 连接建立: sessionId={}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            SnowballMessage msg = objectMapper.readValue(message.getPayload(), SnowballMessage.class);
            Long userId = msg.getUserId();

            // 记录 session -> userId 映射
            if (userId != null) {
                sessionUserMap.put(session.getId(), userId);
            }

            log.debug("收到消息: userId={}, type={}", userId, msg.getType());

            // 检查需要 userId 的消息类型
            if (userId == null && msg.getType() != SnowballMessage.MessageType.ERROR) {
                sendError(session, "用户未登录或 userId 为空");
                return;
            }

            switch (msg.getType()) {
                case MATCH_MAKE:
                    handleMatchMake(session, msg);
                    break;

                case CANCEL_MATCH:
                    handleCancelMatch(userId);
                    break;

                case PLAYER_MOVE:
                case PLAYER_CHARGE:
                case PLAYER_THROW:
                case PLAYER_HIT:
                    handleGameMessage(userId, msg);
                    break;

                case GAME_OVER:
                    handleGameOver(userId, msg);
                    break;

                case GET_STATS:
                    handleGetStats(session, userId);
                    break;

                default:
                    log.warn("未知消息类型: {}", msg.getType());
            }
        } catch (Exception e) {
            log.error("处理消息失败: {}", message.getPayload(), e);
            sendError(session, "消息处理失败: " + e.getMessage());
        }
    }

    /**
     * 处理匹配请求
     */
    private void handleMatchMake(WebSocketSession session, SnowballMessage msg) throws IOException {
        Long userId = msg.getUserId();
        String nickname = msg.getNickname();
        String avatar = msg.getAvatar();

        SnowballMatchManager.WaitingPlayer result = matchManager.joinMatch(userId, nickname, avatar, session);

        if (result == null) {
            sendError(session, "你已在游戏中");
            return;
        }

        matchManager.addSession(userId, session);

        if (result.isMatched()) {
            // 匹配成功，通知双方
            SnowballGameRoom room = matchManager.getPlayerRoom(userId);
            if (room != null) {
                // 发送匹配成功消息
                sendMatchFound(room.getPlayer1(), room.getPlayer2());
                sendMatchFound(room.getPlayer2(), room.getPlayer1());

                // 3秒后开始游戏
                new java.util.Timer().schedule(new java.util.TimerTask() {
                    @Override
                    public void run() {
                        try {
                            matchManager.startGame(room.getRoomId());
                            sendGameStart(room.getPlayer1(), room.getPlayer2());
                            sendGameStart(room.getPlayer2(), room.getPlayer1());

                            // 初始化玩家游戏数据
                            initPlayerGameData(room.getPlayer1().getUserId());
                            initPlayerGameData(room.getPlayer2().getUserId());
                        } catch (Exception e) {
                            log.error("开始游戏失败", e);
                        }
                    }
                }, 3000);
            }
        } else {
            // 等待中
            SnowballMessage waitingMsg = new SnowballMessage();
            waitingMsg.setType(SnowballMessage.MessageType.MATCH_FOUND);
            Map<String, Object> data = new HashMap<>();
            data.put("waiting", true);
            waitingMsg.setData(new SnowballMessage.GameData());
            session.sendMessage(new TextMessage(objectMapper.writeValueAsString(waitingMsg)));
        }
    }

    /**
     * 处理取消匹配
     */
    private void handleCancelMatch(Long userId) {
        matchManager.cancelMatch(userId);
    }

    /**
     * 处理游戏消息（转发给对手）
     */
    private void handleGameMessage(Long userId, SnowballMessage msg) throws IOException {
        SnowballGameRoom room = matchManager.getPlayerRoom(userId);
        if (room == null) {
            return;
        }

        SnowballGameRoom.PlayerInfo opponent = room.getOpponent(userId);
        if (opponent == null || opponent.getSession() == null) {
            return;
        }

        // 转发消息给对手
        SnowballMessage forwardMsg = new SnowballMessage();
        switch (msg.getType()) {
            case PLAYER_MOVE:
                forwardMsg.setType(SnowballMessage.MessageType.OPPONENT_MOVE);
                break;
            case PLAYER_CHARGE:
                forwardMsg.setType(SnowballMessage.MessageType.OPPONENT_CHARGE);
                break;
            case PLAYER_THROW:
                forwardMsg.setType(SnowballMessage.MessageType.OPPONENT_THROW);
                // 记录投掷统计
                recordSnowballThrown(userId);
                break;
            case PLAYER_HIT:
                forwardMsg.setType(SnowballMessage.MessageType.OPPONENT_HIT);
                // 记录命中统计
                recordSnowballHit(userId);
                recordDamageTaken(opponent.getUserId(), msg.getData().damage);
                recordDamageDealt(userId, msg.getData().damage);
                break;
            default:
                return;
        }

        forwardMsg.setData(msg.getData());
        opponent.getSession().sendMessage(new TextMessage(objectMapper.writeValueAsString(forwardMsg)));
    }

    /**
     * 处理游戏结束
     */
    private void handleGameOver(Long userId, SnowballMessage msg) throws IOException {
        SnowballGameRoom room = matchManager.getPlayerRoom(userId);
        if (room == null) {
            return;
        }

        SnowballGameRoom.PlayerInfo opponent = room.getOpponent(userId);
        if (opponent == null) {
            return;
        }

        String winner = msg.getData().winner;
        matchManager.endGame(room.getRoomId());

        // 记录统计数据
        PlayerGameData myData = playerGameDataMap.get(userId);
        PlayerGameData opponentData = playerGameDataMap.get(opponent.getUserId());

        if (myData != null) {
            String myResult = "win".equals(winner) ? "win" : "lose";
            statsService.recordGameResult(
                    userId,
                    myResult,
                    myData.damageDealt,
                    myData.damageTaken,
                    myData.snowballsThrown,
                    myData.snowballsHit
            );
            playerGameDataMap.remove(userId);
        }

        if (opponentData != null) {
            String opponentResult = "win".equals(winner) ? "lose" : "win";
            statsService.recordGameResult(
                    opponent.getUserId(),
                    opponentResult,
                    opponentData.damageDealt,
                    opponentData.damageTaken,
                    opponentData.snowballsThrown,
                    opponentData.snowballsHit
            );
            playerGameDataMap.remove(opponent.getUserId());
        }

        // 通知双方游戏结束
        SnowballMessage endMsg = new SnowballMessage();
        endMsg.setType(SnowballMessage.MessageType.GAME_END);
        SnowballMessage.GameData data = new SnowballMessage.GameData();
        data.winner = winner;
        endMsg.setData(data);

        if (room.getPlayer1().getSession() != null) {
            room.getPlayer1().getSession().sendMessage(new TextMessage(objectMapper.writeValueAsString(endMsg)));
        }
        if (room.getPlayer2().getSession() != null) {
            room.getPlayer2().getSession().sendMessage(new TextMessage(objectMapper.writeValueAsString(endMsg)));
        }

        // 延迟移除房间
        new java.util.Timer().schedule(new java.util.TimerTask() {
            @Override
            public void run() {
                matchManager.removeRoom(room.getRoomId());
            }
        }, 5000);
    }

    /**
     * 处理获取统计
     */
    private void handleGetStats(WebSocketSession session, Long userId) throws IOException {
        SnowballStats stats = statsService.getByUserId(userId);

        SnowballMessage msg = new SnowballMessage();
        msg.setType(SnowballMessage.MessageType.STATS_DATA);

        SnowballMessage.GameData data = new SnowballMessage.GameData();
        // 使用 transient 方式传递统计数据
        Map<String, Object> statsMap = new HashMap<>();
        statsMap.put("totalGames", stats.getTotalGames());
        statsMap.put("wins", stats.getWins());
        statsMap.put("losses", stats.getLosses());
        statsMap.put("draws", stats.getDraws());
        statsMap.put("winRate", stats.getWinRate());
        statsMap.put("currentStreak", stats.getCurrentStreak());
        statsMap.put("maxStreak", stats.getMaxStreak());
        statsMap.put("totalDamageDealt", stats.getTotalDamageDealt());
        statsMap.put("totalDamageTaken", stats.getTotalDamageTaken());
        statsMap.put("totalSnowballsThrown", stats.getTotalSnowballsThrown());
        statsMap.put("totalSnowballsHit", stats.getTotalSnowballsHit());
        statsMap.put("hitRate", stats.getHitRate());

        // 序列化
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(statsMap)));
    }

    private void sendMatchFound(SnowballGameRoom.PlayerInfo player, SnowballGameRoom.PlayerInfo opponent) throws IOException {
        SnowballMessage msg = new SnowballMessage();
        msg.setType(SnowballMessage.MessageType.MATCH_FOUND);

        SnowballMessage.GameData data = new SnowballMessage.GameData();
        data.x = opponent.getUserId().doubleValue();
        data.y = null;  // 占位

        Map<String, Object> opponentInfo = new HashMap<>();
        opponentInfo.put("userId", opponent.getUserId());
        opponentInfo.put("nickname", opponent.getNickname());
        opponentInfo.put("avatar", opponent.getAvatar());
        opponentInfo.put("side", opponent.getSide());

        // 使用自定义消息格式
        Map<String, Object> message = new HashMap<>();
        message.put("type", "MATCH_FOUND");
        message.put("opponent", opponentInfo);
        message.put("yourSide", player.getSide());

        if (player.getSession() != null) {
            player.getSession().sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        }
    }

    private void sendGameStart(SnowballGameRoom.PlayerInfo player, SnowballGameRoom.PlayerInfo opponent) throws IOException {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "GAME_START");

        if (player.getSession() != null) {
            player.getSession().sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
        }
    }

    private void sendError(WebSocketSession session, String error) throws IOException {
        Map<String, Object> message = new HashMap<>();
        message.put("type", "ERROR");
        message.put("message", error);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("WebSocket 连接关闭: sessionId={}, status={}", session.getId(), status);

        // 从映射中获取 userId 并清理
        Long userId = sessionUserMap.remove(session.getId());
        if (userId != null) {
            log.info("清理用户状态: userId={}", userId);

            // 断开连接并获取对手 session
            WebSocketSession opponentSession = matchManager.disconnect(userId);
            playerGameDataMap.remove(userId);

            // 通知对手断线
            if (opponentSession != null && opponentSession.isOpen()) {
                try {
                    Map<String, Object> message = new HashMap<>();
                    message.put("type", "OPPONENT_DISCONNECT");
                    opponentSession.sendMessage(new TextMessage(objectMapper.writeValueAsString(message)));
                    log.info("已通知对手用户 {} 断开连接", userId);
                } catch (Exception e) {
                    log.error("通知对手失败", e);
                }
            }
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket 传输错误: sessionId={}", session.getId(), exception);
    }

    // 初始化玩家游戏数据
    private void initPlayerGameData(Long userId) {
        PlayerGameData data = new PlayerGameData();
        data.damageDealt = 0;
        data.damageTaken = 0;
        data.snowballsThrown = 0;
        data.snowballsHit = 0;
        playerGameDataMap.put(userId, data);
    }

    private void recordSnowballThrown(Long userId) {
        PlayerGameData data = playerGameDataMap.get(userId);
        if (data != null) {
            data.snowballsThrown++;
        }
    }

    private void recordSnowballHit(Long userId) {
        PlayerGameData data = playerGameDataMap.get(userId);
        if (data != null) {
            data.snowballsHit++;
        }
    }

    private void recordDamageDealt(Long userId, int damage) {
        PlayerGameData data = playerGameDataMap.get(userId);
        if (data != null) {
            data.damageDealt += damage;
        }
    }

    private void recordDamageTaken(Long userId, int damage) {
        PlayerGameData data = playerGameDataMap.get(userId);
        if (data != null) {
            data.damageTaken += damage;
        }
    }

    static class PlayerGameData {
        int damageDealt;
        int damageTaken;
        int snowballsThrown;
        int snowballsHit;
    }
}
