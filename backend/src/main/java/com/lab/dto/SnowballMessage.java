package com.lab.dto;

import lombok.Data;

/**
 * 打雪仗游戏消息
 *
 * @author lab
 */
@Data
public class SnowballMessage {

    /**
     * 消息类型
     */
    private MessageType type;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户昵称
     */
    private String nickname;

    /**
     * 用户头像
     */
    private String avatar;

    /**
     * 房间ID
     */
    private String roomId;

    /**
     * 玩家位置 (left/right)
     */
    private String playerSide;

    /**
     * 数据载荷（JSON字符串）
     */
    private GameData data;

    @Data
    public static class GameData {
        // 玩家位置信息
        public Double x;
        public Double y;
        public Integer direction;

        // 雪球信息
        public Double ballX;
        public Double ballY;
        public Double ballVx;
        public Double ballVy;
        public Integer ballRadius;
        public Integer ballDamage;

        // 伤害信息
        public Integer damage;

        // 蓄力信息
        public Boolean isCharging;
        public Integer chargeTime;

        // 游戏结束信息
        public String winner;
        public Integer playerHp;
        public Integer opponentHp;
    }

    public enum MessageType {
        // 客户端发送
        MATCH_MAKE,           // 发起匹配
        CANCEL_MATCH,         // 取消匹配
        PLAYER_MOVE,          // 玩家移动
        PLAYER_CHARGE,        // 玩家蓄力状态
        PLAYER_THROW,         // 玩家投掷
        PLAYER_HIT,           // 玩家被击中
        GAME_OVER,            // 游戏结束
        DISCONNECT,           // 断开连接
        GET_STATS,            // 获取统计数据

        // 服务器发送
        MATCH_FOUND,          // 匹配成功
        GAME_START,           // 游戏开始
        OPPONENT_MOVE,        // 对手移动
        OPPONENT_CHARGE,      // 对手蓄力
        OPPONENT_THROW,       // 对手投掷
        OPPONENT_HIT,         // 对手被击中
        OPPONENT_DISCONNECT,  // 对手断线
        GAME_END,             // 游戏结束
        STATS_DATA,           // 统计数据
        ERROR                 // 错误消息
    }
}
