-- 实验室大事记/里程碑表
CREATE TABLE IF NOT EXISTS `milestone` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '里程碑ID',
    `user_id` BIGINT NOT NULL COMMENT '创建者ID',
    `title` VARCHAR(255) NOT NULL COMMENT '标题',
    `description` TEXT COMMENT '描述内容',
    `category` VARCHAR(50) NOT NULL DEFAULT 'event' COMMENT '分类：award-荣誉奖项, paper-论文发表, project-项目立项, member-人才培养, event-重大事件',
    `event_date` DATE NOT NULL COMMENT '事件日期',
    `icon` VARCHAR(50) DEFAULT '⭐' COMMENT '图标emoji',
    `is_highlight` TINYINT DEFAULT 0 COMMENT '是否高亮：0-否 1-是',
    `sort_order` INT DEFAULT 0 COMMENT '排序权重',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_category` (`category`),
    KEY `idx_event_date` (`event_date`),
    KEY `idx_is_highlight` (`is_highlight`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='实验室大事记';

-- 插入示例数据
INSERT INTO `milestone` (`user_id`, `title`, `description`, `category`, `event_date`, `icon`, `is_highlight`) VALUES
(1, '实验室荣获国家自然科学基金重点项目资助', '项目"面向复杂场景的智能感知与决策关键技术研究"获批立项，资助金额300万元。', 'project', '2024-09-01', '🚀', 1),
(1, '团队论文被 NeurIPS 2024 录用', '论文"Efficient Transformer for Long-range Modeling"被人工智能顶级会议 NeurIPS 2024 录用。', 'paper', '2024-08-15', '📄', 1),
(1, '张三同学获得国家奖学金', '恭喜2022级博士生张三同学凭借优异的科研成果获得国家奖学金。', 'member', '2024-07-20', '🎓', 0),
(1, '实验室获评省级优秀科研团队', '实验室在年度科研评估中表现突出，被评为省级优秀科研团队。', 'award', '2024-06-10', '🏆', 1),
(1, '成功举办第三届人工智能前沿论坛', '本次论坛邀请了国内外10余位知名学者，吸引了300多名参会者。', 'event', '2024-05-25', '⭐', 0),
(1, 'CVPR 2024 论文发表', '论文"Vision-Language Pre-training with Multi-modal Fusion"被计算机视觉顶会 CVPR 2024 录用。', 'paper', '2024-04-18', '📄', 1),
(1, '2024届研究生毕业典礼', '恭喜12位硕士研究生、3位博士研究生顺利毕业，开启人生新篇章。', 'member', '2024-06-30', '🎓', 0),
(1, '与华为公司签署战略合作协议', '双方将在人工智能、大数据等领域开展深度合作，共同推动产学研融合发展。', 'project', '2024-03-15', '🚀', 1),
(1, '实验室网站全新改版上线', '新版网站采用现代化设计，增加了知识库、动态墙等功能模块。', 'event', '2024-02-01', '⭐', 0),
(1, '李四同学获得 ACM SIGKDD 最佳学生论文奖', '恭喜李四同学在 KDD 2023 会议上获此殊荣，这是实验室首次获得该奖项。', 'award', '2023-08-10', '🏆', 1),
(1, '实验室成立十周年庆典', '十年砥砺前行，感谢所有成员的付出与贡献。未来可期，继续前进！', 'event', '2023-06-18', '⭐', 1),
(1, '首届实验室开放日活动', '向全校师生展示实验室科研成果，吸引了200多名参观者。', 'event', '2023-04-22', '⭐', 0);
