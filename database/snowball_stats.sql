-- ----------------------------
-- Table structure for snowball_stats
-- ----------------------------
DROP TABLE IF EXISTS `snowball_stats`;
CREATE TABLE `snowball_stats` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `total_games` int DEFAULT 0 COMMENT '总场次',
  `wins` int DEFAULT 0 COMMENT '胜场',
  `losses` int DEFAULT 0 COMMENT '负场',
  `draws` int DEFAULT 0 COMMENT '平场',
  `win_rate` decimal(5,2) DEFAULT 0 COMMENT '胜率(%)',
  `current_streak` int DEFAULT 0 COMMENT '当前连胜/连败(正连胜,负连败)',
  `max_streak` int DEFAULT 0 COMMENT '最高连胜',
  `total_damage_dealt` int DEFAULT 0 COMMENT '累计造成伤害',
  `total_damage_taken` int DEFAULT 0 COMMENT '累计承受伤害',
  `total_snowballs_thrown` int DEFAULT 0 COMMENT '累计投掷雪球数',
  `total_snowballs_hit` int DEFAULT 0 COMMENT '累计命中雪球数',
  `hit_rate` decimal(5,2) DEFAULT 0 COMMENT '命中率(%)',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  KEY `idx_win_rate` (`win_rate`),
  KEY `idx_total_games` (`total_games`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='打雪仗游戏统计';
