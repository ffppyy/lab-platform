-- 向 doc_category 表插入分类数据
-- 对应 document 表中已有的 category_id: 1, 2, 5

INSERT INTO doc_category (id, name, parent_id, sort_order, created_at) VALUES
(1, '技术文档', 0, 1, NOW()),
(2, '学习笔记', 0, 2, NOW()),
(3, '项目资料', 0, 3, NOW()),
(4, '规范指南', 0, 4, NOW()),
(5, '经验分享', 0, 5, NOW());

-- 如果表中已有数据，使用以下语句替换
-- REPLACE INTO doc_category (id, name, parent_id, sort_order, created_at) VALUES
-- (1, '技术文档', 0, 1, NOW()),
-- (2, '学习笔记', 0, 2, NOW()),
-- (3, '项目资料', 0, 3, NOW()),
-- (4, '规范指南', 0, 4, NOW()),
-- (5, '经验分享', 0, 5, NOW());
