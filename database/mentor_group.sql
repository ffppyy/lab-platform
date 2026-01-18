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

 Date: 18/01/2026 13:25:14
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for mentor_group
-- ----------------------------
DROP TABLE IF EXISTS `mentor_group`;
CREATE TABLE `mentor_group`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '团队ID',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '团队名称',
  `mentor_id` bigint NOT NULL COMMENT '导师用户ID',
  `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '主题色',
  `image` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '团队/星系图片URL',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '团队描述',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 4 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '导师团队表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Records of mentor_group
-- ----------------------------
INSERT INTO `mentor_group` VALUES (1, '贾粉帮', 2, '#3B82F6', 'https://s41.ax1x.com/2026/01/16/pZs1LrQ.jpg', '专注于机器学习和深度学习研究', 1, '2026-01-14 20:26:48', '2026-01-16 20:51:10');
INSERT INTO `mentor_group` VALUES (2, '贾灰党', 2, '#10B981', 'https://s41.ax1x.com/2026/01/16/pZs1T8f.jpg', '专注于数据挖掘和分析', 2, '2026-01-14 20:26:48', '2026-01-16 20:50:55');
INSERT INTO `mentor_group` VALUES (3, '贾黑党', 2, '#F59E0B', 'https://s41.ax1x.com/2026/01/16/pZs1qKg.png', '专注于计算机视觉研究', 3, '2026-01-14 20:26:48', '2026-01-16 20:50:34');

SET FOREIGN_KEY_CHECKS = 1;
