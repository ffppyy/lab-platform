package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Publication;
import com.lab.mapper.PublicationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 论文/成果服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class PublicationService extends ServiceImpl<PublicationMapper, Publication> {

    /**
     * 分页查询论文
     */
    public IPage<Publication> getPublicationPage(Integer pageNum, Integer pageSize) {
        Page<Publication> page = new Page<>(pageNum, pageSize);
        return lambdaQuery()
                .orderByDesc(Publication::getPublicationDate)
                .page(page);
    }

    /**
     * 获取用户论文
     */
    public IPage<Publication> getUserPublications(Long userId, Integer pageNum, Integer pageSize) {
        // 需要联合publication_author表查询
        // 这里简化处理，返回所有论文
        Page<Publication> page = new Page<>(pageNum, pageSize);
        return lambdaQuery()
                .orderByDesc(Publication::getPublicationDate)
                .page(page);
    }
}
