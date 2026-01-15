-- 实验室协作平台初始数据
-- 创建时间: 2024-01-14

-- ==================================================
-- 角色数据
-- ==================================================

INSERT INTO `role` (`role_name`, `role_code`, `description`) VALUES
('超级管理员', 'ADMIN', '系统最高权限'),
('导师', 'MENTOR', '导师角色'),
('学生', 'STUDENT', '学生角色'),
('校友', 'ALUMNI', '已毕业校友');

-- ==================================================
-- 管理员账号 (密码: admin123)
-- ==================================================

INSERT INTO `user` (`username`, `password`, `email`, `real_name`, `status`) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'admin@lab.com', '管理员', 1);

INSERT INTO `user_role` (`user_id`, `role_id`) VALUES (1, 1);

-- ==================================================
-- 测试导师账号 (密码: mentor123)
-- ==================================================

INSERT INTO `user` (`username`, `password`, `email`, `real_name`, `status`) VALUES
('mentor', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'mentor@lab.com', '张教授', 1);

INSERT INTO `user_role` (`user_id`, `role_id`) VALUES (2, 2);

INSERT INTO `user_profile` (`user_id`, `research_direction`, `bio`, `skills`) VALUES
(2, '机器学习、深度学习', '研究方向为机器学习和深度学习，欢迎对AI感兴趣的同学加入。', '["Python", "PyTorch", "TensorFlow", "NLP", "CV"]');

-- ==================================================
-- 测试学生账号 (密码: student123)
-- ==================================================

INSERT INTO `user` (`username`, `password`, `email`, `real_name`, `status`) VALUES
('student', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVKIUi', 'student@lab.com', '李同学', 1);

INSERT INTO `user_role` (`user_id`, `role_id`) VALUES (3, 3);

INSERT INTO `user_profile` (`user_id`, `group_id`, `grade`, `research_direction`, `bio`, `skills`, `entry_date`) VALUES
(3, 1, '2023级', '自然语言处理', '2023年加入实验室，主要研究方向为NLP。', '["Python", "NLP", "BERT", "GPT"]', '2023-09-01');

-- ==================================================
-- 导师团队
-- ==================================================

INSERT INTO `mentor_group` (`name`, `mentor_id`, `color`, `description`, `sort_order`) VALUES
('智能计算团队', 2, '#3B82F6', '专注于机器学习和深度学习研究', 1),
('数据科学团队', 2, '#10B981', '专注于数据挖掘和分析', 2),
('视觉智能团队', 2, '#F59E0B', '专注于计算机视觉研究', 3);

-- ==================================================
-- 文档分类
-- ==================================================

INSERT INTO `doc_category` (`name`, `parent_id`, `sort_order`) VALUES
('新人入门', 0, 1),
('开发实践', 0, 2),
('算法模型', 0, 3),
('项目代码', 0, 4),
('实用资源', 0, 5);

INSERT INTO `doc_category` (`name`, `parent_id`, `sort_order`) VALUES
('实验室生存指南', 1, 1),
('开发环境配置', 1, 2),
('常用工具安装', 1, 3),
('代码规范', 2, 1),
('部署流程', 2, 2),
('调试技巧', 2, 3),
('论文复现笔记', 3, 1),
('实验技巧', 3, 2);

-- ==================================================
-- 示例文档
-- ==================================================

INSERT INTO `document` (`title`, `content`, `category_id`, `author_id`, `view_count`) VALUES
('欢迎来到实验室协作平台', '# 欢迎使用实验室协作平台\n\n这是一个专为实验室团队打造的协作平台，包含以下核心功能：\n\n## 功能介绍\n\n### 1. 星际导师制个人空间\n- 直观展示实验室组织架构\n- 每个成员都有个性化主页\n- 记录成长轨迹\n\n### 2. 知识库\n- Markdown文档编辑\n- 版本控制\n- 全文搜索\n\n### 3. 匿名树洞\n- 真匿名发布\n- 提问、吐槽、建议\n- 自由交流\n\n### 4. 生日祝福\n- 生日自动提醒\n- 祝福留言墙\n\n### 5. 动态墙\n- 发布日常动态\n- 话题互动\n- 点赞评论\n\n### 6. 论文成果展示\n- 集中展示成果\n- 作者关联\n- 内部讨论\n\n## 快速开始\n\n1. 完善个人资料\n2. 浏览知识库文档\n3. 加入团队互动\n\n---\n祝大家使用愉快！', 1, 1, 0),
('实验室环境配置指南', '# 开发环境配置\n\n## Python环境\n\n```bash\n# 安装Anaconda\nwget https://repo.anaconda.com/archive/Anaconda3-2023.09-0-Linux-x86_64.sh\nbash Anaconda3-2023.09-0-Linux-x86_64.sh\n```\n\n## 常用库安装\n\n```bash\npip install torch torchvision torchaudio\npip install transformers\npip install numpy pandas matplotlib\n```\n\n## GPU环境\n\n实验室GPU服务器配置：\n- 服务器地址：192.168.1.100\n- 用户名：请联系管理员\n- 使用Jupyter：http://192.168.1.100:8888', 2, 2, 0);

-- ==================================================
-- 示例动态
-- ==================================================

INSERT INTO `moment` (`user_id`, `content`, `topic`) VALUES
(2, '欢迎新同学加入实验室！大家一起加油！', '#公告'),
(3, '今天成功复现了BERT模型，太开心了！感谢导师的指导。', '#实验日常');

-- ==================================================
-- 示例论文
-- ==================================================

INSERT INTO `publication` (`title`, `abstract`, `venue`, `publication_date`, `type`, `status`, `keywords`) VALUES
('A Deep Learning Approach to Natural Language Processing', 'This paper presents a novel approach to NLP using deep learning techniques.', 'ICLR 2024', '2024-03-15', 'conference', 'published', 'deep learning, nlp, transformer');

INSERT INTO `publication_author` (`publication_id`, `user_id`, `author_name`, `author_order`, `is_corresponding`) VALUES
(1, 2, 'Zhang Professor', 1, 1),
(1, 3, 'Li Student', 2, 0);

-- ==================================================
-- 用户生日示例
-- ==================================================

-- 假设今天有学生生日（示例数据）
-- INSERT INTO `user_birthday` (`user_id`, `birthday_month`, `birthday_day`) VALUES
-- (3, 1, 15);

-- ==================================================
-- 完成初始化
-- ==================================================

-- 显示统计信息
SELECT '数据库初始化完成！' AS message;
SELECT CONCAT('用户数: ', COUNT(*)) AS info FROM `user`;
SELECT CONCAT('角色数: ', COUNT(*)) AS info FROM `role`;
SELECT CONCAT('文档分类数: ', COUNT(*)) AS info FROM `doc_category`;
SELECT CONCAT('文档数: ', COUNT(*)) AS info FROM `document`;
SELECT CONCAT('动态数: ', COUNT(*)) AS info FROM `moment`;
