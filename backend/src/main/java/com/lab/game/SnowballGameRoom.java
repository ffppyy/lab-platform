package com.lab.game;

import com.lab.dto.SnowballMessage;
import lombok.Data;
import org.springframework.web.socket.WebSocketSession;

import java.time.LocalDateTime;

/**
 * 打雪仗游戏房间
 *
 * @author lab
 */
@Data
public class SnowballGameRoom {

    /**
     * 房间ID
     */
    private String roomId;

    /**
     * 玩家1（左侧）
     */
    private PlayerInfo player1;

    /**
     * 玩家2（右侧）
     */
    private PlayerInfo player2;

    /**
     * 游戏状态：waiting(等待开始), playing(游戏中), ended(已结束)
     */
    private String status;

    /**
     * 游戏开始时间
     */
    private LocalDateTime startTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    public SnowballGameRoom(String roomId) {
        this.roomId = roomId;
        this.status = "waiting";
        this.createTime = LocalDateTime.now();
    }

    /**
     * 获取对手
     */
    public PlayerInfo getOpponent(Long userId) {
        if (player1 != null && player1.getUserId().equals(userId)) {
            return player2;
        }
        if (player2 != null && player2.getUserId().equals(userId)) {
            return player1;
        }
        return null;
    }

    /**
     * 检查房间是否已满
     */
    public boolean isFull() {
        return player1 != null && player2 != null;
    }

    /**
     * 检查房间是否为空
     */
    public boolean isEmpty() {
        return player1 == null && player2 == null;
    }

    @Data
    public static class PlayerInfo {
        private Long userId;
        private String nickname;
        private String avatar;
        private WebSocketSession session;
        private Integer hp;           // 当前血量
        private String side;          // left/right
        private LocalDateTime joinTime;
        private LocalDateTime lastHeartbeat;

        public PlayerInfo(Long userId, String nickname, String avatar, WebSocketSession session, String side) {
            this.userId = userId;
            this.nickname = nickname;
            this.avatar = avatar;
            this.session = session;
            this.side = side;
            this.hp = 100;
            this.joinTime = LocalDateTime.now();
            this.lastHeartbeat = LocalDateTime.now();
        }
    }
}
