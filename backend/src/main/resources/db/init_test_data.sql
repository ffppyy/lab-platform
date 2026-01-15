-- 匿名树洞测试数据
-- 如果你想清空表，可以取消下面的注释
-- DELETE FROM anonymous_post;

-- 插入测试数据
INSERT INTO `anonymous_post` (`type`, `content`, `tags`, `upvote_count`, `downvote_count`, `comment_count`, `report_count`, `status`, `created_at`) VALUES
('question', '如何在实验室服务器上配置深度学习环境？有没有详细的教程？', '["环境配置", "深度学习"]', 5, 0, 3, 0, 'visible', NOW()),
('question', '哪位师兄师姐有关于Transformer架构的学习资料可以分享？', '["学习资料", "Transformer"]', 8, 1, 5, 0, 'visible', NOW()),
('venting', '实验室的空调又坏了，夏天真是太难熬了...', '["日常吐槽"]', 12, 0, 8, 0, 'visible', NOW()),
('venting', '为什么每次开会都在饭点？肚子饿得咕咕叫还要听报告...', '["会议", "吐槽"]', 15, 2, 10, 0, 'visible', NOW()),
('suggestion', '建议实验室定期组织技术分享会，大家可以互相学习进步', '["建议", "学习交流"]', 20, 0, 7, 0, 'visible', NOW()),
('suggestion', '能否在休息室添加一些咖啡和零食？加班的时候补充能量', '["福利", "建议"]', 18, 1, 4, 0, 'visible', NOW()),
('question', 'PyTorch和TensorFlow哪个更适合新手入门深度学习？', '["深度学习", "框架选择"]', 25, 3, 12, 0, 'visible', NOW()),
('question', '实验室的GPU资源如何申请？需要填写什么申请表吗？', '["资源申请", "GPU"]', 10, 0, 6, 0, 'visible', NOW()),
('venting', '论文被拒了第三次，心情好复杂...需要小伙伴安慰', '["论文", "情感"]', 30, 0, 15, 0, 'visible', NOW()),
('suggestion', '建议建立一个内部论文讨论小组，每周定期讨论最新论文', '["建议", "学术交流"]', 22, 0, 9, 0, 'visible', NOW());

-- 查询验证
-- SELECT * FROM anonymous_post ORDER BY created_at DESC;
