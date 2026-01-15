package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Document;
import com.lab.entity.DocumentVersion;
import com.lab.mapper.DocumentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文档服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocumentService extends ServiceImpl<DocumentMapper, Document> {

    private final DocumentVersionService documentVersionService;

    /**
     * 分页查询文档
     */
    public IPage<Document> getDocumentPage(Long categoryId, Integer pageNum, Integer pageSize) {
        Page<Document> page = new Page<>(pageNum, pageSize);
        IPage<Document> result = lambdaQuery()
                .eq(categoryId != null, Document::getCategoryId, categoryId)
                .eq(Document::getIsPublic, 1)
                .orderByDesc(Document::getIsTop)
                .orderByDesc(Document::getCreatedAt)
                .page(page);

        // 填充评论数量
        enrichCommentCount(result.getRecords());
        return result;
    }

    /**
     * 搜索文档
     */
    public IPage<Document> searchDocuments(String keyword, Integer pageNum, Integer pageSize) {
        Page<Document> page = new Page<>(pageNum, pageSize);
        IPage<Document> result = baseMapper.searchDocuments(page, keyword);

        // 填充评论数量
        enrichCommentCount(result.getRecords());
        return result;
    }

    /**
     * 批量填充文档的评论数量
     */
    private void enrichCommentCount(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }

        // 收集所有文档ID
        List<Long> documentIds = documents.stream()
                .map(Document::getId)
                .collect(Collectors.toList());

        // 批量查询评论数量
        List<Map<String, Object>> commentCounts = getBaseMapper().getCommentCounts(documentIds);

        // 转换为 Map 方便查找
        Map<Long, Integer> countMap = commentCounts.stream()
                .collect(Collectors.toMap(
                        map -> ((Number) map.get("document_id")).longValue(),
                        map -> ((Number) map.get("comment_count")).intValue()
                ));

        // 填充评论数量
        documents.forEach(doc -> {
            Integer count = countMap.get(doc.getId());
            doc.setCommentCount(count != null ? count : 0);
        });
    }

    /**
     * 增加浏览次数
     */
    public void incrementViewCount(Long id) {
        Document doc = getById(id);
        if (doc != null) {
            doc.setViewCount(doc.getViewCount() + 1);
            updateById(doc);
        }
    }

    /**
     * 更新文档（带版本控制）
     */
    @Transactional
    public boolean updateDocumentWithVersion(Document document, Long userId, String changeLog) {
        // 获取现有文档
        Document existingDoc = getById(document.getId());
        if (existingDoc != null) {
            // 检查内容是否有实际变化
            boolean hasContentChanged = hasDocumentChanged(existingDoc, document);

            if (hasContentChanged) {
                // 只有内容有变化时才保存版本
                documentVersionService.createVersion(existingDoc, userId, changeLog);
            } else {
                System.out.println("文档内容未变化，跳过版本保存");
            }
        }

        // 更新文档
        return updateById(document);
    }

    /**
     * 检查文档是否有实质性变化
     */
    private boolean hasDocumentChanged(Document oldDoc, Document newDoc) {
        // 比较标题
        if (!java.util.Objects.equals(oldDoc.getTitle(), newDoc.getTitle())) {
            return true;
        }

        // 比较内容
        String oldContent = oldDoc.getContent() == null ? "" : oldDoc.getContent();
        String newContent = newDoc.getContent() == null ? "" : newDoc.getContent();
        if (!java.util.Objects.equals(oldContent, newContent)) {
            return true;
        }

        // 比较分类
        if (!java.util.Objects.equals(oldDoc.getCategoryId(), newDoc.getCategoryId())) {
            return true;
        }

        // 比较可见性
        if (!java.util.Objects.equals(oldDoc.getIsPublic(), newDoc.getIsPublic())) {
            return true;
        }

        // 比较置顶状态
        if (!java.util.Objects.equals(oldDoc.getIsTop(), newDoc.getIsTop())) {
            return true;
        }

        // 所有关键字段都没有变化
        return false;
    }

    /**
     * 获取用户创建的文档列表
     */
    public IPage<Document> getUserDocuments(Long userId, Integer pageNum, Integer pageSize) {
        Page<Document> page = new Page<>(pageNum, pageSize);
        IPage<Document> result = lambdaQuery()
                .eq(Document::getAuthorId, userId)
                .orderByDesc(Document::getCreatedAt)
                .page(page);

        // 填充评论数量
        enrichCommentCount(result.getRecords());
        return result;
    }
}
