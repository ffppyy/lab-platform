/*
 Navicat Premium Dump SQL

 Source Server         : czk
 Source Server Type    : MySQL
 Source Server Version : 80040 (8.0.40)
 Source Host           : localhost:3306
 Source Schema         : lab_platform

 Target Server Type    : MySQL
 Target Server Version : 80040 (8.0.40)
 File Encoding         : 65001

 Date: 18/01/2026 21:09:08
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for top_venue
-- ----------------------------
DROP TABLE IF EXISTS `top_venue`;
CREATE TABLE `top_venue`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '期刊/会议名称',
  `type` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '类型：journal-期刊, conference-会议',
  `field` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'CS' COMMENT '学科领域：CS-计算机, AI-人工智能, CV-计算机视觉, ML-机器学习, NLP-自然语言处理',
  `tier` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'A' COMMENT '级别：A-顶类, B-一类, C-二类',
  `base_score` int NULL DEFAULT 100 COMMENT '基础分（第一作者得分）',
  `is_active` tinyint(1) NULL DEFAULT 1 COMMENT '是否启用',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_name`(`name` ASC) USING BTREE,
  INDEX `idx_type`(`type` ASC) USING BTREE,
  INDEX `idx_field`(`field` ASC) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 26 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '顶刊/顶会配置表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of top_venue
-- ----------------------------
INSERT INTO `top_venue` VALUES (1, 'CVPR', 'conference', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (2, 'ICCV', 'conference', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (3, 'NeurIPS', 'conference', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (4, 'ICML', 'conference', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (5, 'ICLR', 'conference', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (6, 'AAAI', 'conference', 'AI', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (7, 'IJCAI', 'conference', 'AI', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (8, 'ACL', 'conference', 'NLP', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (9, 'EMNLP', 'conference', 'NLP', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (10, 'IEEE Transactions on Pattern Analysis and Machine Intelligence', 'journal', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (11, 'IEEE Transactions on Image Processing', 'journal', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (12, 'International Journal of Computer Vision', 'journal', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (13, 'Journal of Machine Learning Research', 'journal', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (14, 'Nature Machine Intelligence', 'journal', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (15, 'IEEE Transactions on Neural Networks and Learning Systems', 'journal', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (16, 'Transactions of the Association for Computational Linguistics', 'journal', 'NLP', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (17, 'IEEE TPAMI', 'journal', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (18, 'TPAMI', 'journal', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (19, 'IEEE TIP', 'journal', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (20, 'TIP', 'journal', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (21, 'IJCV', 'journal', 'CV', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (22, 'JMLR', 'journal', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (23, 'IEEE TNNLS', 'journal', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (24, 'TNNLS', 'journal', 'ML', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');
INSERT INTO `top_venue` VALUES (25, 'TACL', 'journal', 'NLP', 'A', 100, 1, '2026-01-17 12:03:36', '2026-01-17 12:03:36');

SET FOREIGN_KEY_CHECKS = 1;
