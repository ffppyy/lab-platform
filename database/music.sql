-- 音乐表
DROP TABLE IF EXISTS `music`;
CREATE TABLE `music` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '音乐ID',
  `name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '歌曲名称',
  `url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '音乐URL',
  `lyric` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT 'LRC歌词',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `is_enabled` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用：0-禁用，1-启用',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '音乐表' ROW_FORMAT = Dynamic;

-- 音乐配置表
DROP TABLE IF EXISTS `music_config`;
CREATE TABLE `music_config` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `config_key` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '配置键',
  `config_value` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '配置值',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_config_key`(`config_key` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '音乐配置表' ROW_FORMAT = Dynamic;

-- 插入配置（从 site-config.json 迁移）
INSERT INTO `music_config` (`config_key`, `config_value`) VALUES ('autoPlay', 'true');
INSERT INTO `music_config` (`config_key`, `config_value`) VALUES ('showLyric', 'true');
INSERT INTO `music_config` (`config_key`, `config_value`) VALUES ('currentIndex', '0');

-- 插入音乐数据（从 site-config.json 迁移）
INSERT INTO `music` (`name`, `url`, `lyric`, `sort_order`, `is_enabled`) VALUES
('你是谁', 'https://music.163.com/song/media/outer/url?id=566436427.mp3', '[00:00.00] 作词 : 廖俊涛\n[00:01.00] 作曲 : 廖俊涛\n[00:02.00] 编曲 : 廖俊涛/黄竣琮\n[00:03.00] 制作人 : 谭伊哲\n[00:04.00] 混音 : 杜一超\n[00:05.00] 音乐总监 : 谭伊哲\n[00:06.00] 乐队总监 : 黄竣琮\n[00:07.00] 乐队 : TYZ乐队\n[00:08.00] 贝斯 : 王瀚一\n[00:09.00] 键盘 : 王迦奕\n[00:10.00] 鼓 : 龙江浩\n[00:11.00] 吉他 : 黄竣琮\n[00:12.00] 电脑工程 : 黄竣琮\n[00:13.00] 制作发行 : 哇唧唧哇\n[00:14.88] 并没要求有谁能体会\n[00:18.48] 更别善做慈悲\n[00:21.77] 同情才不会给我安慰\n[00:24.72] 反而让我流泪\n[00:28.39] 走得越近心越像刺猬\n[00:32.05] 从未卸下防备\n[00:34.95] 不如早就把我向外推\n[00:38.77] 彻底粉碎\n[00:45.24] 在你眼中我是谁\n[00:51.46] 你想我代替谁\n[00:57.87] 彼此交换喜悲\n[01:04.62] 爱的多的人总先掉眼泪\n[01:11.24] 在我眼中你是谁\n[01:18.56] 霸占被爱的滋味\n[01:24.53] 拥抱让你好累\n[01:31.16] 爱的多的人总先变虚伪\n[02:05.04] 在你眼中我是谁\n[02:11.96] 你想我代替谁\n[02:18.71] 彼此交换喜悲\n[02:24.66] 爱的多的人总先掉眼泪\n[02:31.93] 在我眼中你是谁\n[02:38.43] 霸占被爱的滋味\n[02:45.08] 拥抱让你好累\n[02:51.38] 爱的多的人总先变虚伪\n[02:58.65] 在我眼中你是谁\n[03:04.84] 霸占被爱的滋味\n[03:11.45] 拥抱让你好累\n[03:17.92] 爱的多的人总先变虚伪\n[03:25.16] 在我眼中你是谁\n[03:31.79] 霸占被爱的滋味\n[03:38.28] 拥抱让你好累\n[03:44.65] 爱的多的人总先变虚伪\n[03:51.43] 爱的多的人总先变虚伪\n[03:58.53] 爱总让我掉虚伪的眼泪', 1, 1);

INSERT INTO `music` (`name`, `url`, `lyric`, `sort_order`, `is_enabled`) VALUES
('玻璃', 'https://music.163.com/song/media/outer/url?id=3337563955.mp3', '[00:00.00] 词 : 张博闻\n[00:01.00] 曲 : 张博闻\n[00:02.00] 编曲 : 张博闻\n[00:03.00] 制作人 : 张博闻\n[00:04.00] 吉他 : 张博闻\n[00:05.00] 贝斯 : 张博闻\n[00:06.00] 鼓 : 张博闻\n[00:07.00] 录音 : 张博闻\n[00:08.00] 和声/配唱 : 张博闻\n[00:09.00] 音频编辑 : 张博闻\n[00:10.00] 混音/母带 : 张博闻\n[00:11.00] 特别鸣谢 : 郑冰冰/仝乐天/伍世捷\n[00:12.00] SP : SPOREMUSIC斯爆音乐\n[00:13.47]听隔墙有只耳朵\n[00:17.04]没有字句能逃脱\n[00:21.45]笑你 论你\n[00:28.05]面孔由众人决策\n[00:31.62]心脏被戳了再戳\n[00:35.73]怪我 脆弱\n[00:42.21]谁在迫切的将邪恶不断散射\n[00:49.41]规则让洁白永远无入场资格\n[00:56.58]听说越过这条河星辰漫天飘过\n[01:03.81]表面沉默 万剑穿过\n[01:43.62]墙后有一只耳朵\n[01:47.35]反对又时刻附和\n[01:51.61]猜你 议你\n[01:58.12]一字一句的揣测\n[02:01.63]谁的哭泣不值得\n[02:06.01]挑拨 预测\n[02:12.32]谁在迫切的将邪恶不断散射\n[02:19.59]规则让洁白永远无入场资格\n[02:26.76]听说越过这条河星辰漫天飘过\n[02:33.72]表面沉默 万剑穿过\n[03:02.82]谁在阴恻的将苦难肆意割舍\n[03:09.84]宿命让挣脱从来不有承托者\n[03:17.13]今天这手臂又再添几条红色\n[03:24.45]听众人说 我不是我\n[03:36.87]听说明天总会将过去抚摸\n[03:44.43]听说那金色只在少数中出没\n[03:51.51]等到会有一天经过无人看我\n[03:58.89]再对我说 我就是我', 2, 1);
