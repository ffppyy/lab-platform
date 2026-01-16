-- 实验室协作平台数据库表结构
-- 创建时间: 2024-01-14

-- ==================================================
-- 用户与权限模块
-- ==================================================

-- 用户表
CREATE TABLE `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `password` VARCHAR(200) NOT NULL COMMENT '密码（加密）',
    `email` VARCHAR(100) COMMENT '邮箱',
    `phone` VARCHAR(20) COMMENT '手机号',
    `real_name` VARCHAR(50) COMMENT '真实姓名',
    `status` TINYINT DEFAULT 1 COMMENT '状态：1-正常 0-禁用',
    `last_login_time` DATETIME COMMENT '最后登录时间',
    `last_login_ip` VARCHAR(50) COMMENT '最后登录IP',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 角色表
CREATE TABLE `role` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    `role_name` VARCHAR(50) NOT NULL COMMENT '角色名称',
    `role_code` VARCHAR(50) NOT NULL COMMENT '角色编码',
    `description` VARCHAR(200) COMMENT '描述',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 用户角色关联表
CREATE TABLE `user_role` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `role_id` BIGINT NOT NULL COMMENT '角色ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_role` (`user_id`, `role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

-- ==================================================
-- 星际空间模块
-- ==================================================

-- 导师团队表
CREATE TABLE `mentor_group` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '团队ID',
    `name` VARCHAR(100) NOT NULL COMMENT '团队名称',
    `mentor_id` BIGINT NOT NULL COMMENT '导师用户ID',
    `color` VARCHAR(20) NOT NULL COMMENT '主题色',
    `description` TEXT COMMENT '团队描述',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导师团队表';

-- 用户资料扩展表
CREATE TABLE `user_profile` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `group_id` BIGINT COMMENT '所属团队ID',
    `grade` VARCHAR(20) COMMENT '年级',
    `research_direction` VARCHAR(200) COMMENT '研究方向',
    `avatar` VARCHAR(500) COMMENT '头像URL',
    `bio` TEXT COMMENT '个人简介',
    `motto` VARCHAR(200) COMMENT '个人语录',
    `skills` VARCHAR(500) COMMENT '技能标签（JSON数组）',
    `activity_score` INT DEFAULT 0 COMMENT '活跃度分数',
    `entry_date` DATE COMMENT '入学日期',
    `graduation_date` DATE COMMENT '预计毕业日期',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户资料扩展表';

-- 用户语录表
CREATE TABLE `user_quote` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `user_id` BIGINT NOT NULL COMMENT '所属用户ID',
    `content` TEXT NOT NULL COMMENT '语录内容',
    `is_anonymous` TINYINT DEFAULT 0 COMMENT '是否匿名发布',
    `is_hidden` TINYINT DEFAULT 0 COMMENT '是否被本人隐藏',
    `created_by` BIGINT COMMENT '创建者ID（可匿名）',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户语录表';

-- 用户成长轨迹表
CREATE TABLE `user_timeline` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `event_type` VARCHAR(50) COMMENT '事件类型',
    `title` VARCHAR(200) NOT NULL COMMENT '标题',
    `description` TEXT COMMENT '描述',
    `event_date` DATE COMMENT '事件日期',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户成长轨迹表';

-- ==================================================
-- 知识库模块
-- ==================================================

-- 文档分类表
CREATE TABLE `doc_category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `name` VARCHAR(100) NOT NULL COMMENT '分类名称',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父分类ID，0表示顶级',
    `sort_order` INT DEFAULT 0 COMMENT '排序',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档分类表';

-- 文档表
CREATE TABLE `document` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '文档ID',
    `title` VARCHAR(200) NOT NULL COMMENT '标题',
    `content` MEDIUMTEXT NOT NULL COMMENT 'Markdown内容',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `author_id` BIGINT NOT NULL COMMENT '作者ID',
    `view_count` INT DEFAULT 0 COMMENT '浏览次数',
    `like_count` INT DEFAULT 0 COMMENT '点赞数',
    `dislike_count` INT DEFAULT 0 COMMENT '点踩数',
    `comment_count` INT DEFAULT 0 COMMENT '评论数',
    `is_public` TINYINT DEFAULT 1 COMMENT '是否公开',
    `is_top` TINYINT DEFAULT 0 COMMENT '是否置顶',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_category` (`category_id`),
    KEY `idx_author` (`author_id`),
    FULLTEXT KEY `idx_content` (`title`, `content`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档表';

-- 文档版本历史表
CREATE TABLE `document_version` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `version_number` INT NOT NULL COMMENT '版本号',
    `content` MEDIUMTEXT COMMENT '内容快照',
    `change_log` VARCHAR(500) COMMENT '变更说明',
    `created_by` BIGINT NOT NULL COMMENT '创建者ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_doc_version` (`document_id`, `version_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档版本历史表';

-- 文档评论表
CREATE TABLE `doc_comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `user_id` BIGINT NOT NULL COMMENT '评论者ID',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父评论ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_document` (`document_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档评论表';

-- ==================================================
-- 匿名树洞模块
-- ==================================================

-- 匿名帖子表
CREATE TABLE `anonymous_post` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子ID',
    `type` ENUM('question', 'venting', 'suggestion') NOT NULL COMMENT '类型',
    `content` TEXT NOT NULL COMMENT '内容',
    `tags` VARCHAR(500) COMMENT '标签（JSON数组）',
    `upvote_count` INT DEFAULT 0 COMMENT '赞同数',
    `downvote_count` INT DEFAULT 0 COMMENT '反对数',
    `comment_count` INT DEFAULT 0 COMMENT '评论数',
    `report_count` INT DEFAULT 0 COMMENT '举报次数',
    `status` ENUM('visible', 'hidden', 'processed') DEFAULT 'visible' COMMENT '状态',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status_created` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='匿名帖子表';

-- 匿名评论表
CREATE TABLE `anonymous_comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `post_id` BIGINT NOT NULL COMMENT '帖子ID',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `upvote_count` INT DEFAULT 0 COMMENT '赞同数',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_post` (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='匿名评论表';

-- 投票记录表
CREATE TABLE `post_vote_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `post_id` BIGINT NOT NULL COMMENT '帖子ID',
    `fingerprint` VARCHAR(100) NOT NULL COMMENT '用户指纹',
    `vote_type` TINYINT NOT NULL COMMENT '1:赞同 2:反对',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_post_fingerprint` (`post_id`, `fingerprint`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='投票记录表';

-- ==================================================
-- 生日祝福模块
-- ==================================================

-- 用户生日信息表
CREATE TABLE `user_birthday` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `birthday_month` TINYINT NOT NULL COMMENT '生日月份(1-12)',
    `birthday_day` TINYINT NOT NULL COMMENT '生日日期(1-31)',
    `is_public` TINYINT DEFAULT 1 COMMENT '是否公开生日',
    `accept_wishes` TINYINT DEFAULT 1 COMMENT '是否接收祝福',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户生日信息表';

-- 生日祝福记录表
CREATE TABLE `birthday_wish` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `user_id` BIGINT NOT NULL COMMENT '寿星用户ID',
    `sender_id` BIGINT COMMENT '发送者ID，NULL表示匿名',
    `content` TEXT NOT NULL COMMENT '祝福内容',
    `wish_year` INT NOT NULL COMMENT '祝福年份',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_year` (`user_id`, `wish_year`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生日祝福记录表';

-- ==================================================
-- 动态墙模块
-- ==================================================

-- 动态表
CREATE TABLE `moment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '发布者ID',
    `content` TEXT COMMENT '文字内容',
    `images` JSON COMMENT '图片URL数组',
    `link_url` VARCHAR(500) COMMENT '分享链接',
    `link_title` VARCHAR(200) COMMENT '链接标题',
    `link_desc` VARCHAR(500) COMMENT '链接描述',
    `link_image` VARCHAR(500) COMMENT '链接预览图',
    `topic` VARCHAR(100) COMMENT '话题标签',
    `mentions` JSON COMMENT '@提及的用户ID数组',
    `is_pinned` TINYINT DEFAULT 0 COMMENT '是否置顶',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_created` (`user_id`, `created_at`),
    KEY `idx_topic` (`topic`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态表';

-- 动态互动统计表
CREATE TABLE `moment_interaction` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `moment_id` BIGINT NOT NULL COMMENT '动态ID',
    `reaction_type` VARCHAR(20) COMMENT '表情类型',
    `reaction_count` INT DEFAULT 0 COMMENT '该表情数量',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_moment_reaction` (`moment_id`, `reaction_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态互动统计表';

-- 动态评论表
CREATE TABLE `moment_comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `moment_id` BIGINT NOT NULL COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '评论者ID',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父评论ID',
    `reply_to_user_id` BIGINT COMMENT '回复给谁',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_moment` (`moment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态评论表';

-- 动态点赞记录表
CREATE TABLE `moment_like` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `moment_id` BIGINT NOT NULL COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '点赞用户ID',
    `reaction_type` VARCHAR(20) DEFAULT 'like' COMMENT '表情类型',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_moment_user` (`moment_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态点赞记录表';

-- 动态收藏表
CREATE TABLE `moment_favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `moment_id` BIGINT NOT NULL COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '收藏用户ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_moment_fav` (`moment_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态收藏表';

-- ==================================================
-- 论文成果模块
-- ==================================================

-- 论文/成果表
CREATE TABLE `publication` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '论文ID',
    `title` VARCHAR(500) NOT NULL COMMENT '标题',
    `abstract` TEXT COMMENT '摘要',
    `venue` VARCHAR(200) COMMENT '发表期刊/会议',
    `publication_date` DATE COMMENT '发表日期',
    `doi` VARCHAR(100) COMMENT 'DOI号',
    `arxiv_id` VARCHAR(50) COMMENT 'arXiv号',
    `citation_count` INT DEFAULT 0 COMMENT '被引次数',
    `pdf_url` VARCHAR(500) COMMENT 'PDF链接',
    `code_url` VARCHAR(500) COMMENT '代码仓库链接',
    `dataset_url` VARCHAR(500) COMMENT '数据集链接',
    `project_url` VARCHAR(500) COMMENT '项目主页',
    `type` ENUM('journal', 'conference', 'preprint', 'other') DEFAULT 'other' COMMENT '类型',
    `status` ENUM('published', 'in_review', 'prepared') DEFAULT 'prepared' COMMENT '状态',
    `keywords` VARCHAR(500) COMMENT '关键词',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_venue` (`venue`),
    KEY `idx_date` (`publication_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论文/成果表';

-- 论文作者关联表
CREATE TABLE `publication_author` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `publication_id` BIGINT NOT NULL COMMENT '论文ID',
    `user_id` BIGINT COMMENT '关联的用户ID（实验室成员）',
    `author_name` VARCHAR(100) NOT NULL COMMENT '作者姓名',
    `author_order` INT NOT NULL COMMENT '作者顺序',
    `is_corresponding` TINYINT DEFAULT 0 COMMENT '是否通讯作者',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user` (`user_id`),
    KEY `idx_pub` (`publication_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论文作者关联表';

-- 论文讨论表
CREATE TABLE `publication_discussion` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
    `publication_id` BIGINT NOT NULL COMMENT '论文ID',
    `user_id` BIGINT NOT NULL COMMENT '讨论者ID',
    `content` TEXT NOT NULL COMMENT '讨论内容',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_publication` (`publication_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论文讨论表';

-- ==================================================
-- 索引优化
-- ==================================================

-- 添加复合索引
ALTER TABLE `moment` ADD INDEX `idx_pinned_created` (`is_pinned`, `created_at`);
ALTER TABLE `document` ADD INDEX `idx_public_created` (`is_public`, `created_at`);
ALTER TABLE `anonymous_post` ADD INDEX `idx_type_status` (`type`, `status`);
