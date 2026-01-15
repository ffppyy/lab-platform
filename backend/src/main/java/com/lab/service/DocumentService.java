package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Document;
import com.lab.mapper.DocumentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 文档服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocumentService extends ServiceImpl<DocumentMapper, Document> {

    /**
     * 分页查询文档
     */
    public IPage<Document> getDocumentPage(Long categoryId, Integer pageNum, Integer pageSize) {
        Page<Document> page = new Page<>(pageNum, pageSize);
        return lambdaQuery()
                .eq(categoryId != null, Document::getCategoryId, categoryId)
                .eq(Document::getIsPublic, 1)
                .orderByDesc(Document::getIsTop)
                .orderByDesc(Document::getCreatedAt)
                .page(page);
    }

    /**
     * 搜索文档
     */
    public IPage<Document> searchDocuments(String keyword, Integer pageNum, Integer pageSize) {
        Page<Document> page = new Page<>(pageNum, pageSize);
        return baseMapper.searchDocuments(page, keyword);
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
}
