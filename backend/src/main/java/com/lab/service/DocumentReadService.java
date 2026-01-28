package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.DocumentRead;
import com.lab.mapper.DocumentReadMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 文档阅读记录服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocumentReadService extends ServiceImpl<DocumentReadMapper, DocumentRead> {

    /**
     * 标记文档为已读
     */
    public void markAsRead(Long userId, Long documentId) {
        // 检查是否已存在阅读记录
        DocumentRead existing = lambdaQuery()
                .eq(DocumentRead::getUserId, userId)
                .eq(DocumentRead::getDocumentId, documentId)
                .one();

        if (existing != null) {
            // 更新最近阅读时间
            existing.setLastReadAt(LocalDateTime.now());
            updateById(existing);
        } else {
            // 创建新的阅读记录
            DocumentRead record = new DocumentRead();
            record.setUserId(userId);
            record.setDocumentId(documentId);
            record.setReadAt(LocalDateTime.now());
            record.setLastReadAt(LocalDateTime.now());
            save(record);
        }
    }

    /**
     * 检查文档是否已读
     */
    public boolean isRead(Long userId, Long documentId) {
        return lambdaQuery()
                .eq(DocumentRead::getUserId, userId)
                .eq(DocumentRead::getDocumentId, documentId)
                .count() > 0;
    }

    /**
     * 获取用户已读的所有文档ID
     */
    public Set<Long> getReadDocumentIds(Long userId) {
        List<Long> ids = getBaseMapper().getReadDocumentIds(userId);
        return new HashSet<>(ids);
    }

    /**
     * 批量检查文档是否已读
     */
    public Set<Long> getReadDocumentIds(Long userId, List<Long> documentIds) {
        if (documentIds == null || documentIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Long> ids = getBaseMapper().getReadDocumentIdsByList(userId, documentIds);
        return new HashSet<>(ids);
    }

    /**
     * 获取用户的阅读统计
     */
    public long getReadCount(Long userId) {
        return lambdaQuery()
                .eq(DocumentRead::getUserId, userId)
                .count();
    }
}
