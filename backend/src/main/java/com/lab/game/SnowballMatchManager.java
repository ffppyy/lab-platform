package com.lab.game;

import com.lab.dto.SnowballMessage;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 打雪仗匹配管理器
 *
 * @author lab
 */
@Slf4j
@Component
public class SnowballMatchManager {

    /**
     * 匹配队列（等待中的玩家）
     */
    private final Queue<WaitingPlayer> matchQueue = new LinkedList<>();

    /**
     * 用户ID -> 等待中的玩家
     */
    private final Map<Long, WaitingPlayer> waitingPlayers = new ConcurrentHashMap<>();

    /**
     * 房间ID -> 游戏房间
     */
    private final Map<String, SnowballGameRoom> gameRooms = new ConcurrentHashMap<>();

    /**
     * 用户ID -> 房间ID
     */
    private final Map<Long, String> userRoomMap = new ConcurrentHashMap<>();

    /**
     * 用户ID -> WebSocket Session
     */
    private final Map<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();

    private static final String ROOM_ID_PREFIX = "snowball_";
    private static long roomCounter = 0;

    /**
     * 玩家加入匹配队列
     */
    public synchronized WaitingPlayer joinMatch(Long userId, String nickname, String avatar, WebSocketSession session) {
        // 检查是否已经在队列中
        if (waitingPlayers.containsKey(userId)) {
            log.info("用户 {} 已在匹配队列中", userId);
            return waitingPlayers.get(userId);
        }

        // 检查是否已在游戏中
        if (userRoomMap.containsKey(userId)) {
            log.info("用户 {} 已在游戏房间中", userId);
            return null;
        }

        WaitingPlayer player = new WaitingPlayer(userId, nickname, avatar, session);
        userSessions.put(userId, session);

        if (matchQueue.isEmpty()) {
            // 队列为空，加入等待
            matchQueue.offer(player);
            waitingPlayers.put(userId, player);
            log.info("用户 {} 加入匹配队列，当前队列大小: {}", userId, matchQueue.size());
            return player;
        } else {
            // 队列有人，取出队首匹配
            WaitingPlayer opponent = matchQueue.poll();
            waitingPlayers.remove(opponent.getUserId());

            log.info("匹配成功: {} vs {}", userId, opponent.getUserId());

            // 创建游戏房间
            String roomId = ROOM_ID_PREFIX + (++roomCounter);
            SnowballGameRoom room = new SnowballGameRoom(roomId);

            // 分配位置
            SnowballGameRoom.PlayerInfo player1 = new SnowballGameRoom.PlayerInfo(
                    opponent.getUserId(), opponent.getNickname(), opponent.getAvatar(), opponent.getSession(), "left");
            SnowballGameRoom.PlayerInfo player2 = new SnowballGameRoom.PlayerInfo(
                    userId, nickname, avatar, session, "right");

            room.setPlayer1(player1);
            room.setPlayer2(player2);
            room.setStatus("waiting");

            gameRooms.put(roomId, room);
            userRoomMap.put(opponent.getUserId(), roomId);
            userRoomMap.put(userId, roomId);

            player.setRoomId(roomId);
            player.setMatched(true);
            player.setOpponent(new OpponentInfo(userId, nickname, avatar));

            opponent.setRoomId(roomId);
            opponent.setMatched(true);
            opponent.setOpponent(new OpponentInfo(opponent.getUserId(), opponent.getNickname(), opponent.getAvatar()));

            return player;
        }
    }

    /**
     * 取消匹配
     */
    public synchronized boolean cancelMatch(Long userId) {
        WaitingPlayer player = waitingPlayers.remove(userId);
        if (player != null) {
            matchQueue.remove(player);
            userSessions.remove(userId);
            log.info("用户 {} 取消匹配", userId);
            return true;
        }
        return false;
    }

    /**
     * 玩家断开连接，返回对手的 Session 用于通知
     */
    public synchronized WebSocketSession disconnect(Long userId) {
        // 从匹配队列移除
        cancelMatch(userId);

        WebSocketSession opponentSession = null;

        // 从游戏房间移除
        String roomId = userRoomMap.remove(userId);
        if (roomId != null) {
            SnowballGameRoom room = gameRooms.get(roomId);
            if (room != null) {
                // 获取对手 Session（在移除玩家之前）
                SnowballGameRoom.PlayerInfo opponent = room.getOpponent(userId);
                if (opponent != null) {
                    opponentSession = opponent.getSession();
                }

                // 从房间中移除玩家
                if (room.getPlayer1() != null && room.getPlayer1().getUserId().equals(userId)) {
                    room.setPlayer1(null);
                } else if (room.getPlayer2() != null && room.getPlayer2().getUserId().equals(userId)) {
                    room.setPlayer2(null);
                }

                // 如果房间空了，删除房间
                if (room.isEmpty()) {
                    gameRooms.remove(roomId);
                }
            }
        }

        userSessions.remove(userId);
        return opponentSession;
    }

    /**
     * 获取游戏房间
     */
    public SnowballGameRoom getGameRoom(String roomId) {
        return gameRooms.get(roomId);
    }

    /**
     * 获取玩家所在房间
     */
    public SnowballGameRoom getPlayerRoom(Long userId) {
        String roomId = userRoomMap.get(userId);
        return roomId != null ? gameRooms.get(roomId) : null;
    }

    /**
     * 获取玩家的对手 Session
     */
    public WebSocketSession getOpponentSession(Long userId) {
        SnowballGameRoom room = getPlayerRoom(userId);
        if (room != null) {
            SnowballGameRoom.PlayerInfo opponent = room.getOpponent(userId);
            if (opponent != null) {
                return opponent.getSession();
            }
        }
        return null;
    }

    /**
     * 开始游戏
     */
    public void startGame(String roomId) {
        SnowballGameRoom room = gameRooms.get(roomId);
        if (room != null) {
            room.setStatus("playing");
            room.setStartTime(java.time.LocalDateTime.now());
            log.info("房间 {} 游戏开始", roomId);
        }
    }

    /**
     * 结束游戏
     */
    public void endGame(String roomId) {
        SnowballGameRoom room = gameRooms.get(roomId);
        if (room != null) {
            room.setStatus("ended");
            log.info("房间 {} 游戏结束", roomId);
        }
    }

    /**
     * 移除房间
     */
    public void removeRoom(String roomId) {
        SnowballGameRoom room = gameRooms.remove(roomId);
        if (room != null) {
            if (room.getPlayer1() != null) {
                userRoomMap.remove(room.getPlayer1().getUserId());
            }
            if (room.getPlayer2() != null) {
                userRoomMap.remove(room.getPlayer2().getUserId());
            }
        }
    }

    /**
     * 保存Session
     */
    public void addSession(Long userId, WebSocketSession session) {
        userSessions.put(userId, session);
    }

    /**
     * 获取Session
     */
    public WebSocketSession getSession(Long userId) {
        return userSessions.get(userId);
    }

    @Data
    public static class WaitingPlayer {
        private Long userId;
        private String nickname;
        private String avatar;
        private WebSocketSession session;
        private String roomId;
        private boolean matched;
        private OpponentInfo opponent;
        private long joinTime;

        public WaitingPlayer(Long userId, String nickname, String avatar, WebSocketSession session) {
            this.userId = userId;
            this.nickname = nickname;
            this.avatar = avatar;
            this.session = session;
            this.joinTime = System.currentTimeMillis();
            this.matched = false;
        }
    }

    @Data
    public static class OpponentInfo {
        private Long userId;
        private String nickname;
        private String avatar;

        public OpponentInfo(Long userId, String nickname, String avatar) {
            this.userId = userId;
            this.nickname = nickname;
            this.avatar = avatar;
        }
    }
}
