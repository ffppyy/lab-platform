-- 实验室相册表
CREATE TABLE IF NOT EXISTS `photo` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '照片ID',
    `user_id` BIGINT NOT NULL COMMENT '上传者ID',
    `title` VARCHAR(255) NOT NULL COMMENT '照片标题',
    `description` TEXT COMMENT '照片描述',
    `url` VARCHAR(500) NOT NULL COMMENT '照片URL',
    `thumbnail_url` VARCHAR(500) COMMENT '缩略图URL',
    `category` VARCHAR(50) NOT NULL DEFAULT 'daily' COMMENT '分类：activity-团建活动, seminar-学术研讨, graduation-毕业季, daily-日常瞬间, award-荣誉时刻',
    `photo_date` DATETIME COMMENT '拍摄日期',
    `file_size` BIGINT COMMENT '文件大小(字节)',
    `width` INT COMMENT '图片宽度',
    `height` INT COMMENT '图片高度',
    `view_count` INT DEFAULT 0 COMMENT '查看次数',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_category` (`category`),
    KEY `idx_photo_date` (`photo_date`),
    KEY `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='实验室相册';

-- 插入示例数据
INSERT INTO `photo` (`user_id`, `title`, `description`, `url`, `thumbnail_url`, `category`, `photo_date`) VALUES
(1, '2024年度团建活动', '实验室全体成员户外团建', 'https://picsum.photos/seed/lab1/800/600', 'https://picsum.photos/seed/lab1/400/300', 'activity', '2024-06-15 10:00:00'),
(1, '学术研讨会', '与国际专家进行学术交流', 'https://picsum.photos/seed/lab2/800/600', 'https://picsum.photos/seed/lab2/400/300', 'seminar', '2024-05-20 14:00:00'),
(1, '2024届毕业典礼', '恭喜各位同学顺利毕业', 'https://picsum.photos/seed/lab3/800/600', 'https://picsum.photos/seed/lab3/400/300', 'graduation', '2024-06-30 09:00:00'),
(1, '实验室日常', '认真工作的小伙伴们', 'https://picsum.photos/seed/lab4/800/600', 'https://picsum.photos/seed/lab4/400/300', 'daily', '2024-04-10 15:30:00'),
(1, '最佳论文奖', '恭喜团队获得顶会最佳论文奖', 'https://picsum.photos/seed/lab5/800/600', 'https://picsum.photos/seed/lab5/400/300', 'award', '2024-03-25 16:00:00'),
(1, '新年聚餐', '新年快乐，万事如意', 'https://picsum.photos/seed/lab6/800/600', 'https://picsum.photos/seed/lab6/400/300', 'activity', '2024-01-05 18:00:00'),
(1, '组会讨论', '每周例行组会', 'https://picsum.photos/seed/lab7/800/600', 'https://picsum.photos/seed/lab7/400/300', 'seminar', '2024-02-28 10:00:00'),
(1, '实验室搬迁', '新实验室正式启用', 'https://picsum.photos/seed/lab8/800/600', 'https://picsum.photos/seed/lab8/400/300', 'daily', '2023-12-20 09:00:00');
