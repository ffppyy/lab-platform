-- 插入测试学生数据
-- 为三个团队分别插入 20、15、5 名学生
-- 创建时间: 2026-01-16

-- ==================================================
-- 团队1: 智能计算团队 - 20名学生
-- ==================================================

-- 插入用户数据 (ID: 10-29)
INSERT INTO `user` (`username`, `password`, `email`, `real_name`, `status`) VALUES
('student1_1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_1@lab.com', '王小明', 1),
('student1_2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_2@lab.com', '李华', 1),
('student1_3', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_3@lab.com', '张伟', 1),
('student1_4', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_4@lab.com', '刘洋', 1),
('student1_5', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_5@lab.com', '陈静', 1),
('student1_6', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_6@lab.com', '杨秀英', 1),
('student1_7', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_7@lab.com', '赵敏', 1),
('student1_8', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_8@lab.com', '周强', 1),
('student1_9', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_9@lab.com', '吴磊', 1),
('student1_10', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_10@lab.com', '郑婷', 1),
('student1_11', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_11@lab.com', '孙浩', 1),
('student1_12', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_12@lab.com', '朱丽', 1),
('student1_13', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_13@lab.com', '胡军', 1),
('student1_14', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_14@lab.com', '林雪', 1),
('student1_15', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_15@lab.com', '高勇', 1),
('student1_16', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_16@lab.com', '何娜', 1),
('student1_17', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_17@lab.com', '邓超', 1),
('student1_18', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_18@lab.com', '彭飞', 1),
('student1_19', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_19@lab.com', '韩梅', 1),
('student1_20', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student1_20@lab.com', '曹阳', 1);

-- 插入用户档案和角色 (ID: 10-29, 活跃度 50-200)
INSERT INTO `user_profile` (`user_id`, `group_id`, `grade`, `research_direction`, `bio`, `motto`, `activity_score`, `entry_date`) VALUES
(10, 1, '2023级博士', '深度学习', '专注于神经网络架构研究，发表多篇顶会论文', '深度决定高度', 200, '2023-09-01'),
(11, 1, '2023级硕士', '自然语言处理', 'BERT模型改进，擅长文本分类任务', '持续学习，永不止步', 180, '2023-09-01'),
(12, 1, '2022级博士', '计算机视觉', '目标检测与图像分割专家', '代码改变世界', 165, '2022-09-01'),
(13, 1, '2024级硕士', '强化学习', '多智能体协作学习研究', '智勇双全', 150, '2024-09-01'),
(14, 1, '2023级硕士', '知识图谱', '大规模知识表示与推理', '知识就是力量', 145, '2023-09-01'),
(15, 1, '2022级硕士', '推荐系统', '深度推荐算法优化', '精益求精', 135, '2022-09-01'),
(16, 1, '2024级博士', '机器学习', '元学习与迁移学习', '学无止境', 125, '2024-09-01'),
(17, 1, '2023级硕士', '语音识别', '端到端语音模型', '听见未来的声音', 115, '2023-09-01'),
(18, 1, '2022级博士', '时间序列预测', '金融时序数据挖掘', '数据驱动决策', 110, '2022-09-01'),
(19, 1, '2024级硕士', '图像生成', 'GAN与Diffusion Models', '创意无限', 105, '2024-09-01'),
(20, 1, '2023级硕士', '模型压缩', '神经网络剪枝与量化', '小而美', 100, '2023-09-01'),
(21, 1, '2024级硕士', '联邦学习', '隐私保护机器学习', '隐私即安全', 95, '2024-09-01'),
(22, 1, '2023级博士', '自动驾驶', '多传感器融合', '驶向未来', 90, '2023-09-01'),
(23, 1, '2022级硕士', '医学影像', '病灶自动检测', 'AI服务医疗', 85, '2022-09-01'),
(24, 1, '2024级硕士', '视频理解', '动作识别与分析', '看清世界的本质', 80, '2024-09-01'),
(25, 1, '2023级博士', '机器翻译', '低资源语言翻译', '架起语言的桥梁', 75, '2023-09-01'),
(26, 1, '2024级硕士', '数据挖掘', '社交网络分析', '从数据中发现价值', 70, '2024-09-01'),
(27, 1, '2023级硕士', '异常检测', '工业质检应用', '质量即生命', 65, '2023-09-01'),
(28, 1, '2022级博士', '机器人学习', 'Sim2Real迁移', '让机器人走进生活', 60, '2022-09-01'),
(29, 1, '2024级硕士', '可解释AI', '模型解释性研究', '知其然知其所以然', 55, '2024-09-01');

INSERT INTO `user_role` (`user_id`, `role_id`) VALUES
(10, 3), (11, 3), (12, 3), (13, 3), (14, 3),
(15, 3), (16, 3), (17, 3), (18, 3), (19, 3),
(20, 3), (21, 3), (22, 3), (23, 3), (24, 3),
(25, 3), (26, 3), (27, 3), (28, 3), (29, 3);

-- ==================================================
-- 团队2: 数据科学团队 - 15名学生
-- ==================================================

-- 插入用户数据 (ID: 30-44)
INSERT INTO `user` (`username`, `password`, `email`, `real_name`, `status`) VALUES
('student2_1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_1@lab.com', '黄磊', 1),
('student2_2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_2@lab.com', '谢娜', 1),
('student2_3', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_3@lab.com', '唐杰', 1),
('student2_4', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_4@lab.com', '袁泉', 1),
('student2_5', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_5@lab.com', '马腾', 1),
('student2_6', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_6@lab.com', '董伟', 1),
('student2_7', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_7@lab.com', '于洋', 1),
('student2_8', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_8@lab.com', '萧蔷', 1),
('student2_9', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_9@lab.com', '程峰', 1),
('student2_10', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_10@lab.com', '章子怡', 1),
('student2_11', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_11@lab.com', '邹凯', 1),
('student2_12', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_12@lab.com', '熊黛林', 1),
('student2_13', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_13@lab.com', '蔡依林', 1),
('student2_14', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_14@lab.com', '鹿晗', 1),
('student2_15', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student2_15@lab.com', '宋丹丹', 1);

-- 插入用户档案和角色 (ID: 30-44, 活跃度 40-150)
INSERT INTO `user_profile` (`user_id`, `group_id`, `grade`, `research_direction`, `bio`, `motto`, `activity_score`, `entry_date`) VALUES
(30, 2, '2023级博士', '大数据分析', '分布式计算与数据挖掘', '数据是新石油', 150, '2023-09-01'),
(31, 2, '2023级硕士', '数据可视化', '交互式可视化系统开发', '一图胜千言', 135, '2023-09-01'),
(32, 2, '2024级博士', '流式计算', '实时数据处理框架', '实时响应，即刻行动', 125, '2024-09-01'),
(33, 2, '2023级硕士', '图神经网络', '社交网络与图分析', '万物皆有联系', 115, '2023-09-01'),
(34, 2, '2022级硕士', '时空数据挖掘', '轨迹预测与推荐', '时空见证未来', 105, '2022-09-01'),
(35, 2, '2024级博士', '数据库优化', '查询优化与索引设计', '速度源于效率', 100, '2024-09-01'),
(36, 2, '2023级硕士', '文本挖掘', '舆情分析与情感计算', '洞察人心', 95, '2023-09-01'),
(37, 2, '2024级硕士', '商业智能', '数据仓库与OLAP', '决策基于数据', 90, '2024-09-01'),
(38, 2, '2023级博士', '用户画像', '用户行为分析', '理解用户，服务用户', 85, '2023-09-01'),
(39, 2, '2022级硕士', '推荐算法', '协同过滤与深度推荐', '发现未知的兴趣', 80, '2022-09-01'),
(40, 2, '2024级硕士', 'A/B测试', '实验设计与效果评估', '实验验证真理', 75, '2024-09-01'),
(41, 2, '2023级博士', '数据安全', '隐私保护与加密', '安全是基石', 70, '2023-09-01'),
(42, 2, '2024级硕士', '因果推断', '因果发现与效应估计', '知因果，明事理', 65, '2024-09-01'),
(43, 2, '2023级硕士', '时间序列分析', '预测与异常检测', '预见未来', 60, '2023-09-01'),
(44, 2, '2022级博士', '统计学习', '高维统计推断', '统计揭示规律', 55, '2022-09-01');

INSERT INTO `user_role` (`user_id`, `role_id`) VALUES
(30, 3), (31, 3), (32, 3), (33, 3), (34, 3),
(35, 3), (36, 3), (37, 3), (38, 3), (39, 3),
(40, 3), (41, 3), (42, 3), (43, 3), (44, 3);

-- ==================================================
-- 团队3: 视觉智能团队 - 5名学生
-- ==================================================

-- 插入用户数据 (ID: 45-49)
INSERT INTO `user` (`username`, `password`, `email`, `real_name`, `status`) VALUES
('student3_1', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student3_1@lab.com', '范冰冰', 1),
('student3_2', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student3_2@lab.com', '李易峰', 1),
('student3_3', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student3_3@lab.com', '杨幂', 1),
('student3_4', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student3_4@lab.com', '吴亦凡', 1),
('student3_5', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student3_5@lab.com', '刘诗诗', 1);

-- 插入用户档案和角色 (ID: 45-49, 活跃度 30-100)
INSERT INTO `user_profile` (`user_id`, `group_id`, `grade`, `research_direction`, `bio`, `motto`, `activity_score`, `entry_date`) VALUES
(45, 3, '2023级博士', '目标检测', 'YOLO系列模型优化', '精准定位每一刻', 100, '2023-09-01'),
(46, 3, '2024级硕士', '图像分割', '语义分割与实例分割', '分割精细，理解深入', 85, '2024-09-01'),
(47, 3, '2023级硕士', '人脸识别', '跨模态人脸识别', '看见每个独特的你', 70, '2023-09-01'),
(48, 3, '2022级博士', '视频分析', '视频行为识别', '捕捉动态的精彩', 55, '2022-09-01'),
(49, 3, '2024级硕士', '图像生成', 'StyleGAN研究', '创造不可能的视觉', 40, '2024-09-01');

INSERT INTO `user_role` (`user_id`, `role_id`) VALUES
(45, 3), (46, 3), (47, 3), (48, 3), (49, 3);

-- ==================================================
-- 统计查询
-- ==================================================

SELECT '测试数据插入完成！' AS message;
SELECT '各团队成员统计:' AS info;
SELECT
    mg.name AS team_name,
    COUNT(up.user_id) AS student_count,
    MIN(up.activity_score) AS min_activity,
    MAX(up.activity_score) AS max_activity,
    ROUND(AVG(up.activity_score), 1) AS avg_activity
FROM mentor_group mg
LEFT JOIN user_profile up ON mg.id = up.group_id
GROUP BY mg.id, mg.name
ORDER BY mg.id;
