package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.DocumentCategory;
import com.lab.mapper.DocumentCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 文档分类服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocumentCategoryService extends ServiceImpl<DocumentCategoryMapper, DocumentCategory> {

    /**
     * 获取所有分类（带文档数量）
     */
    public List<DocumentCategory> getCategoriesWithCount() {
        return getBaseMapper().getCategoriesWithCount();
    }

    /**
     * 获取所有分类（按排序）
     */
    public List<DocumentCategory> getAllCategories() {
        return lambdaQuery()
                .orderByAsc(DocumentCategory::getSortOrder)
                .orderByAsc(DocumentCategory::getId)
                .list();
    }
}
