-- 资源链接分类表
CREATE TABLE IF NOT EXISTS `resource_link_category` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `name` varchar(50) NOT NULL COMMENT '分类名称',
  `icon` varchar(10) DEFAULT NULL COMMENT '分类图标(emoji)',
  `color` varchar(20) DEFAULT '#539dfd' COMMENT '分类颜色',
  `sort_order` int DEFAULT 0 COMMENT '排序权重',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源链接分类表';

-- 资源链接表
CREATE TABLE IF NOT EXISTS `resource_link` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '链接ID',
  `title` varchar(100) NOT NULL COMMENT '链接标题',
  `description` varchar(500) DEFAULT NULL COMMENT '链接描述',
  `url` varchar(500) NOT NULL COMMENT '链接地址',
  `icon` varchar(500) DEFAULT NULL COMMENT '链接图标URL',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `user_id` bigint DEFAULT NULL COMMENT '提交用户ID',
  `status` tinyint DEFAULT 1 COMMENT '状态：0-待审核 1-已通过 2-已拒绝',
  `is_featured` tinyint DEFAULT 0 COMMENT '是否精选：0-否 1-是',
  `click_count` int DEFAULT 0 COMMENT '点击次数',
  `sort_order` int DEFAULT 0 COMMENT '排序权重',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_category_id` (`category_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='资源链接表';

-- 插入默认分类
INSERT INTO `resource_link_category` (`name`, `icon`, `color`, `sort_order`) VALUES
('常用工具', '🔧', '#6366f1', 1),
('学术网站', '📚', '#0ea5e9', 2),
('AI 资源', '🤖', '#10b981', 3),
('开发资源', '💻', '#f59e0b', 4),
('友情链接', '🤝', '#ec4899', 5);

-- 插入一些示例数据
INSERT INTO `resource_link` (`title`, `description`, `url`, `icon`, `category_id`, `status`, `is_featured`, `sort_order`) VALUES
-- 常用工具
('ChatGPT', 'OpenAI 的 AI 对话助手', 'https://chat.openai.com', 'https://cdn.oaistatic.com/assets/apple-touch-icon-mz9nytnj.webp', 1, 1, 1, 1),
('Claude', 'Anthropic 的 AI 助手', 'https://claude.ai', 'https://claude.ai/images/claude_app_icon.png', 1, 1, 1, 2),
('GitHub', '全球最大的代码托管平台', 'https://github.com', 'https://github.githubassets.com/favicons/favicon.svg', 1, 1, 1, 3),
('Overleaf', '在线 LaTeX 编辑器', 'https://www.overleaf.com', 'https://www.overleaf.com/favicon.ico', 1, 1, 0, 4),
('Notion', '笔记与协作工具', 'https://notion.so', 'https://www.notion.so/images/favicon.ico', 1, 1, 0, 5),
('Zotero', '文献管理工具', 'https://www.zotero.org', 'https://www.zotero.org/support/_media/logo/zotero_48x48x32.png', 1, 1, 0, 6),

-- 学术网站
('Google Scholar', '谷歌学术搜索', 'https://scholar.google.com', 'https://scholar.google.com/favicon.ico', 2, 1, 1, 1),
('IEEE Xplore', 'IEEE 数字图书馆', 'https://ieeexplore.ieee.org', 'https://ieeexplore.ieee.org/favicon.ico', 2, 1, 1, 2),
('ACM DL', 'ACM 数字图书馆', 'https://dl.acm.org', 'https://dl.acm.org/favicon.ico', 2, 1, 0, 3),
('arXiv', '预印本论文平台', 'https://arxiv.org', 'https://static.arxiv.org/static/browse/0.3.4/images/icons/favicon.ico', 2, 1, 1, 4),
('Semantic Scholar', 'AI 驱动的学术搜索', 'https://www.semanticscholar.org', 'https://www.semanticscholar.org/favicon.ico', 2, 1, 0, 5),
('DBLP', '计算机科学文献库', 'https://dblp.org', 'https://dblp.org/img/favicon.ico', 2, 1, 0, 6),

-- AI 资源
('Hugging Face', 'AI 模型与数据集平台', 'https://huggingface.co', 'https://huggingface.co/favicon.ico', 3, 1, 1, 1),
('Papers With Code', '论文代码实现', 'https://paperswithcode.com', 'https://paperswithcode.com/favicon.ico', 3, 1, 1, 2),
('Kaggle', '数据科学竞赛平台', 'https://www.kaggle.com', 'https://www.kaggle.com/favicon.ico', 3, 1, 0, 3),
('PyTorch', '深度学习框架', 'https://pytorch.org', 'https://pytorch.org/favicon.ico', 3, 1, 0, 4),
('TensorFlow', '机器学习平台', 'https://tensorflow.org', 'https://www.tensorflow.org/favicon.ico', 3, 1, 0, 5),
('OpenAI', 'AI 研究实验室', 'https://openai.com', 'https://openai.com/favicon.ico', 3, 1, 0, 6),

-- 开发资源
('Stack Overflow', '程序员问答社区', 'https://stackoverflow.com', 'https://cdn.sstatic.net/Sites/stackoverflow/Img/favicon.ico', 4, 1, 1, 1),
('MDN Web Docs', 'Web 开发文档', 'https://developer.mozilla.org', 'https://developer.mozilla.org/favicon-48x48.cbbd161b.png', 4, 1, 1, 2),
('npm', 'Node.js 包管理器', 'https://www.npmjs.com', 'https://static-production.npmjs.com/58a19602036db1daee0d7863c94673a4.png', 4, 1, 0, 3),
('Can I Use', '浏览器兼容性查询', 'https://caniuse.com', 'https://caniuse.com/img/favicon-128.png', 4, 1, 0, 4),
('CodePen', '前端代码演示平台', 'https://codepen.io', 'https://cpwebassets.codepen.io/assets/favicon/favicon-aec34940fbc1a6e787974dcd360f2c6b63348d4b1f4e06c77743096d55480f33.ico', 4, 1, 0, 5),
('Vercel', '前端部署平台', 'https://vercel.com', 'https://assets.vercel.com/image/upload/front/favicon/vercel/favicon.ico', 4, 1, 0, 6);
