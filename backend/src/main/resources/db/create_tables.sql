-- 用户语录表
CREATE TABLE IF NOT EXISTS `user_quote` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '语录ID',
    `user_id` BIGINT NOT NULL COMMENT '所属用户ID',
    `content` TEXT NOT NULL COMMENT '语录内容',
    `is_anonymous` TINYINT DEFAULT 0 COMMENT '是否匿名发布',
    `is_hidden` TINYINT DEFAULT 0 COMMENT '是否被本人隐藏',
    `created_by` BIGINT COMMENT '创建者ID（可匿名）',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户语录表';

-- 用户成长轨迹表
CREATE TABLE IF NOT EXISTS `user_timeline` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '轨迹ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `event_type` VARCHAR(50) COMMENT '事件类型',
    `title` VARCHAR(200) NOT NULL COMMENT '标题',
    `description` TEXT COMMENT '描述',
    `event_date` DATE COMMENT '事件日期',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_event_date` (`event_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户成长轨迹表';

-- 动态表
CREATE TABLE IF NOT EXISTS `moment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '发布者ID',
    `content` TEXT COMMENT '文字内容',
    `images` JSON COMMENT '图片URL数组',
    `link_url` VARCHAR(500) COMMENT '分享链接',
    `link_title` VARCHAR(200) COMMENT '链接标题',
    `link_desc` TEXT COMMENT '链接描述',
    `link_image` VARCHAR(500) COMMENT '链接预览图',
    `topic` VARCHAR(100) COMMENT '话题标签',
    `mentions` JSON COMMENT '@提及的用户ID数组',
    `is_pinned` TINYINT DEFAULT 0 COMMENT '是否置顶',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_topic` (`topic`),
    KEY `idx_created_at` (`created_at`),
    KEY `idx_is_pinned` (`is_pinned`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态表';

-- 动态表情反应表
CREATE TABLE IF NOT EXISTS `moment_reaction` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '反应ID',
    `moment_id` BIGINT NOT NULL COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '反应者ID',
    `reaction_type` VARCHAR(20) NOT NULL COMMENT '反应类型: like, love, fire, celebrate, surprised',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_moment_user` (`moment_id`, `user_id`),
    KEY `idx_moment_id` (`moment_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_reaction_type` (`reaction_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态表情反应表';

-- 评论表
CREATE TABLE IF NOT EXISTS `comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '评论ID',
    `moment_id` BIGINT NOT NULL COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '评论者ID',
    `parent_id` BIGINT DEFAULT NULL COMMENT '被回复的评论ID（顶级评论为null）',
    `reply_to_user_id` BIGINT DEFAULT NULL COMMENT '被回复的用户ID（顶级评论为null）',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_moment_id` (`moment_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评论表';

-- 收藏表
CREATE TABLE IF NOT EXISTS `favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `moment_id` BIGINT NOT NULL COMMENT '动态ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_moment` (`user_id`, `moment_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_moment_id` (`moment_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏表';

-- 论文/成果表
CREATE TABLE IF NOT EXISTS `publication` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '论文ID',
    `title` VARCHAR(500) NOT NULL COMMENT '标题',
    `authors` JSON NOT NULL COMMENT '作者列表，包含姓名和是否实验室成员',
    `abstract` TEXT COMMENT '摘要',
    `venue` VARCHAR(200) COMMENT '发表期刊/会议',
    `publication_date` DATE COMMENT '发表日期',
    `doi` VARCHAR(100) COMMENT 'DOI号',
    `arxiv_id` VARCHAR(50) COMMENT 'arXiv号',
    `citation_count` INT DEFAULT 0 COMMENT '被引次数（手动填写）',
    `pdf_url` VARCHAR(500) COMMENT 'PDF链接',
    `code_url` VARCHAR(500) COMMENT '代码仓库链接',
    `dataset_url` VARCHAR(500) COMMENT '数据集链接',
    `project_url` VARCHAR(500) COMMENT '项目主页',
    `type` ENUM('journal', 'conference', 'preprint', 'other') DEFAULT 'other' COMMENT '类型',
    `status` ENUM('published', 'in_review', 'prepared') DEFAULT 'prepared' COMMENT '状态',
    `keywords` VARCHAR(500) COMMENT '关键词，逗号分隔',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_venue` (`venue`),
    INDEX `idx_date` (`publication_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='论文/成果表';

-- 用户生日信息表
CREATE TABLE IF NOT EXISTS `user_birthday` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '生日ID',
    `user_id` BIGINT NOT NULL UNIQUE COMMENT '用户ID',
    `birthday_month` TINYINT NOT NULL COMMENT '生日月份(1-12)',
    `birthday_day` TINYINT NOT NULL COMMENT '生日日期(1-31)',
    `is_public` TINYINT DEFAULT 1 COMMENT '是否公开生日',
    `accept_wishes` TINYINT DEFAULT 1 COMMENT '是否接收祝福',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    INDEX `idx_birthday` (`birthday_month`, `birthday_day`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户生日信息表';

-- 生日祝福记录表
CREATE TABLE IF NOT EXISTS `birthday_wish` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '祝福ID',
    `user_id` BIGINT NOT NULL COMMENT '寿星用户ID',
    `sender_id` BIGINT COMMENT '发送者ID，NULL表示匿名',
    `content` TEXT NOT NULL COMMENT '祝福内容',
    `wish_year` INT NOT NULL COMMENT '祝福年份',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_user_year` (`user_id`, `wish_year`),
    INDEX `idx_sender` (`sender_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='生日祝福记录表';

-- 文档版本历史表
CREATE TABLE IF NOT EXISTS `document_version` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '版本ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `version_number` INT NOT NULL COMMENT '版本号',
    `content` MEDIUMTEXT COMMENT '内容快照',
    `change_log` VARCHAR(500) COMMENT '变更说明',
    `created_by` BIGINT NOT NULL COMMENT '创建者ID',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_doc_version` (`document_id`, `version_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档版本历史表';

-- 文档投票表
CREATE TABLE IF NOT EXISTS `document_vote` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '投票ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `user_id` BIGINT NOT NULL COMMENT '投票者ID',
    `vote_type` VARCHAR(10) NOT NULL COMMENT '投票类型: up（点赞）, down（点踩）',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_doc_user` (`document_id`, `user_id`),
    KEY `idx_document_id` (`document_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_vote_type` (`vote_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档投票表';

-- 文档评论表
CREATE TABLE IF NOT EXISTS `doc_comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '评论ID',
    `document_id` BIGINT NOT NULL COMMENT '文档ID',
    `user_id` BIGINT NOT NULL COMMENT '评论者ID',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父评论ID，0表示顶级评论',
    `content` TEXT NOT NULL COMMENT '评论内容',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_document_id` (`document_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档评论表';

-- 匿名帖子表
CREATE TABLE IF NOT EXISTS `anonymous_post` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '帖子ID',
    `type` VARCHAR(20) NOT NULL COMMENT '类型：question-提问, venting-吐槽, suggestion-建议',
    `content` TEXT NOT NULL COMMENT '内容',
    `tags` JSON COMMENT '标签，JSON数组',
    `upvote_count` INT DEFAULT 0 COMMENT '赞同数',
    `downvote_count` INT DEFAULT 0 COMMENT '反对数',
    `comment_count` INT DEFAULT 0 COMMENT '评论数',
    `report_count` INT DEFAULT 0 COMMENT '举报次数',
    `status` VARCHAR(20) DEFAULT 'visible' COMMENT '状态：visible-可见, hidden-隐藏, processed-已处理',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_status_created` (`status`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='匿名帖子表';
