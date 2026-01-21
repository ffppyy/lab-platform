/*
 * Hall of Fame (名人堂) Database Schema
 *
 * 用于存储毕业师兄师姐的去向信息
 * Date: 2026-01-21
 */

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for company (企业信息表)
-- ----------------------------
DROP TABLE IF EXISTS `company`;
CREATE TABLE `company` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '企业ID',
  `name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '企业名称',
  `name_en` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '企业英文名',
  `logo` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '企业Logo URL',
  `industry` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '行业领域',
  `company_type` enum('tech','internet','finance','research','education','government','other') CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'tech' COMMENT '企业类型',
  `scale` enum('startup','small','medium','large','giant') CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'large' COMMENT '企业规模',
  `location` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '总部所在地',
  `website` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '官网',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '企业简介',
  `is_famous` tinyint NULL DEFAULT 0 COMMENT '是否知名企业(用于排序展示)',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序权重',
  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_name`(`name` ASC) USING BTREE,
  INDEX `idx_company_type`(`company_type` ASC) USING BTREE,
  INDEX `idx_industry`(`industry` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '企业信息表' ROW_FORMAT = Dynamic;

-- ----------------------------
-- Table structure for alumni (校友/毕业生信息表)
-- ----------------------------
DROP TABLE IF EXISTS `alumni`;
CREATE TABLE `alumni` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` bigint NULL DEFAULT NULL COMMENT '关联用户ID(如果是系统注册用户)',
  `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL COMMENT '姓名',
  `avatar` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '头像URL',
  `gender` enum('male','female','unknown') CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'unknown' COMMENT '性别',

  -- 学历背景
  `undergraduate_school` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '本科院校',
  `undergraduate_major` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '本科专业',
  `undergraduate_year` int NULL DEFAULT NULL COMMENT '本科入学年份',
  `master_school` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '硕士院校',
  `master_major` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '硕士专业',
  `master_year` int NULL DEFAULT NULL COMMENT '硕士入学年份',
  `phd_school` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '博士院校',
  `phd_major` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '博士专业',
  `phd_year` int NULL DEFAULT NULL COMMENT '博士入学年份',
  `highest_degree` enum('bachelor','master','phd') CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'master' COMMENT '最高学历',

  -- 实验室信息
  `group_id` bigint NULL DEFAULT NULL COMMENT '所属导师团队ID',
  `research_direction` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '研究方向',
  `entry_year` int NULL DEFAULT NULL COMMENT '进入实验室年份',
  `graduation_year` int NULL DEFAULT NULL COMMENT '毕业年份',

  -- 就业去向
  `company_id` bigint NULL DEFAULT NULL COMMENT '就职企业ID',
  `company_name` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '就职企业名称(冗余字段,支持未录入企业)',
  `position` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '职位',
  `department` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '部门',
  `work_location` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '工作地点',
  `join_year` int NULL DEFAULT NULL COMMENT '入职年份',
  `destination_type` enum('industry','academia','startup','overseas','other') CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT 'industry' COMMENT '去向类型: industry-企业, academia-学术界, startup-创业, overseas-出国, other-其他',

  -- 学术/继续深造
  `postdoc_institution` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '博后机构(如继续深造)',
  `faculty_institution` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '任职高校(如进入学术界)',
  `faculty_title` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '学术头衔: 助理教授/副教授/教授等',

  -- 其他信息
  `achievements` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '主要成就/荣誉',
  `story` text CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL COMMENT '经历分享/心得',
  `contact_email` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '联系邮箱(可选公开)',
  `linkedin` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT 'LinkedIn主页',
  `personal_website` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NULL DEFAULT NULL COMMENT '个人主页',

  -- 状态控制
  `is_public` tinyint NULL DEFAULT 1 COMMENT '是否公开展示',
  `is_featured` tinyint NULL DEFAULT 0 COMMENT '是否精选(首页展示)',
  `sort_order` int NULL DEFAULT 0 COMMENT '排序权重',
  `view_count` int NULL DEFAULT 0 COMMENT '浏览次数',

  `created_at` datetime NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `created_by` bigint NULL DEFAULT NULL COMMENT '创建者ID',

  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_company_id`(`company_id` ASC) USING BTREE,
  INDEX `idx_group_id`(`group_id` ASC) USING BTREE,
  INDEX `idx_graduation_year`(`graduation_year` ASC) USING BTREE,
  INDEX `idx_destination_type`(`destination_type` ASC) USING BTREE,
  INDEX `idx_highest_degree`(`highest_degree` ASC) USING BTREE,
  INDEX `idx_is_public`(`is_public` ASC) USING BTREE,
  INDEX `idx_is_featured`(`is_featured` ASC) USING BTREE,
  CONSTRAINT `fk_alumni_company` FOREIGN KEY (`company_id`) REFERENCES `company` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
  -- 如果mentor_group表存在，可以取消下面的注释
  -- , CONSTRAINT `fk_alumni_group` FOREIGN KEY (`group_id`) REFERENCES `mentor_group` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '校友/毕业生信息表(名人堂)' ROW_FORMAT = Dynamic;

-- ----------------------------
-- 插入一些示例企业数据
-- ----------------------------
INSERT INTO `company` (`name`, `name_en`, `logo`, `industry`, `company_type`, `scale`, `location`, `is_famous`, `sort_order`) VALUES
('阿里巴巴', 'Alibaba', 'https://img.alicdn.com/tfs/TB1Ly5oS3HqK1RjSZFPXXcwapXa-238-54.png', '互联网/电商', 'internet', 'giant', '杭州', 1, 100),
('腾讯', 'Tencent', 'https://mat1.gtimg.com/pingjs/ext2020/qqindex2018/dist/img/qq_logo_2x.png', '互联网/社交', 'internet', 'giant', '深圳', 1, 99),
('字节跳动', 'ByteDance', 'https://lf3-static.bytednsdoc.com/obj/eden-cn/uhbfnupenuhf/favicon.ico', '互联网/短视频', 'internet', 'giant', '北京', 1, 98),
('华为', 'Huawei', 'https://www.huawei.com/-/media/corporate/images/home/logo/huawei_logo.png', '通信/ICT', 'tech', 'giant', '深圳', 1, 97),
('百度', 'Baidu', 'https://www.baidu.com/img/flexible/logo/pc/result.png', '互联网/AI', 'internet', 'giant', '北京', 1, 96),
('美团', 'Meituan', 'https://s3plus.meituan.net/v1/mss_e2821d7f0cfe4ac1bf9202ecf9590e67/cdn-prod/file:7b3dd3f3/logo.png', '互联网/本地生活', 'internet', 'giant', '北京', 1, 95),
('京东', 'JD.com', 'https://img14.360buyimg.com/img/jfs/t1/218261/11/35375/5756/6549b9b0F74a36e7c/6cdf42e46c397caf.png', '互联网/电商', 'internet', 'giant', '北京', 1, 94),
('小米', 'Xiaomi', 'https://s01.mifile.cn/favicon.ico', '消费电子/IoT', 'tech', 'giant', '北京', 1, 93),
('网易', 'NetEase', 'https://static.ws.126.net/163/favicon.ico', '互联网/游戏', 'internet', 'giant', '杭州', 1, 92),
('快手', 'Kuaishou', 'https://www.kuaishou.com/favicon.ico', '互联网/短视频', 'internet', 'large', '北京', 1, 91),
('微软中国', 'Microsoft China', 'https://img-prod-cms-rt-microsoft-com.akamaized.net/cms/api/am/imageFileData/RE1Mu3b', '软件/云计算', 'tech', 'giant', '北京', 1, 90),
('谷歌中国', 'Google China', 'https://www.google.com/favicon.ico', '互联网/AI', 'tech', 'giant', '北京', 1, 89),
('亚马逊中国', 'Amazon China', 'https://www.amazon.com/favicon.ico', '互联网/云计算', 'internet', 'giant', '北京', 1, 88),
('浙江大学', 'Zhejiang University', NULL, '高等教育', 'education', 'large', '杭州', 1, 80),
('清华大学', 'Tsinghua University', NULL, '高等教育', 'education', 'large', '北京', 1, 80),
('北京大学', 'Peking University', NULL, '高等教育', 'education', 'large', '北京', 1, 80),
('中国科学院', 'Chinese Academy of Sciences', NULL, '科研机构', 'research', 'large', '北京', 1, 79);

SET FOREIGN_KEY_CHECKS = 1;
