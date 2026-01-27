-- =============================================
-- 游戏表 - 存储实验室游戏信息
-- =============================================

CREATE TABLE IF NOT EXISTS `game` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '游戏ID',
  `name` varchar(100) NOT NULL COMMENT '游戏名称',
  `type` varchar(20) NOT NULL COMMENT '游戏类型：board-桌游, mobile-手游, pc-端游, console-主机, other-其他',
  `description` text COMMENT '游戏简介',
  `cover_image` varchar(500) DEFAULT NULL COMMENT '封面图片',
  `min_players` int DEFAULT 1 COMMENT '最少玩家数',
  `max_players` int DEFAULT NULL COMMENT '最多玩家数',
  `play_time` varchar(50) DEFAULT NULL COMMENT '游戏时长',
  `difficulty` varchar(20) DEFAULT 'medium' COMMENT '难度：easy/medium/hard',
  `platform` varchar(100) DEFAULT NULL COMMENT '平台',
  `tags` varchar(255) DEFAULT NULL COMMENT '标签，逗号分隔',

  -- 实验室相关
  `owned_by_lab` tinyint(1) DEFAULT 0 COMMENT '实验室是否拥有',
  `owner_user_id` bigint DEFAULT NULL COMMENT '私人拥有者ID（可借）',
  `location` varchar(100) DEFAULT NULL COMMENT '存放位置',

  `want_play_count` int DEFAULT 0 COMMENT '想玩人数',
  `created_by` bigint DEFAULT NULL COMMENT '添加者ID',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='游戏';

-- =============================================
-- 用户想玩游戏
-- =============================================

CREATE TABLE IF NOT EXISTS `user_game_want` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `game_id` bigint NOT NULL,
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_game` (`user_id`, `game_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='想玩游戏';

-- 示例数据
INSERT INTO `game` (`name`, `type`, `description`, `min_players`, `max_players`, `play_time`, `difficulty`, `platform`, `tags`, `owned_by_lab`, `location`, `created_by`) VALUES
('阿瓦隆', 'board', '经典身份推理桌游，好人阵营与坏人阵营的对抗，考验逻辑推理和心理博弈。', 5, 10, '30-60分钟', 'medium', '实体桌游', '推理,阵营,社交', 1, '实验室桌游柜', 1),
('狼人杀', 'board', '多人社交推理游戏，通过发言和投票找出隐藏的狼人。', 8, 18, '30-60分钟', 'easy', '实体桌游', '推理,阵营,社交', 1, '实验室桌游柜', 1),
('双人成行', 'pc', '必须双人合作的冒险游戏，TGA年度最佳，合作游戏天花板。', 2, 2, '10-15小时', 'medium', 'Steam', '合作,冒险,剧情', 0, NULL, 1),
('王者荣耀', 'mobile', '5V5竞技MOBA手游，组队开黑首选。', 1, 10, '15-30分钟', 'medium', 'iOS/Android', 'MOBA,竞技', 0, NULL, 1),
('卡坦岛', 'board', '经典资源管理和交易桌游，德式桌游入门之作。', 3, 4, '60-90分钟', 'medium', '实体桌游', '策略,交易', 1, '实验室桌游柜', 1);
