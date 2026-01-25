package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.ResourceLink;
import com.lab.entity.ResourceLinkCategory;
import com.lab.mapper.ResourceLinkCategoryMapper;
import com.lab.mapper.ResourceLinkMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 资源链接服务
 */
@Service
public class ResourceLinkService extends ServiceImpl<ResourceLinkMapper, ResourceLink> {

    @Autowired
    private ResourceLinkMapper resourceLinkMapper;

    @Autowired
    private ResourceLinkCategoryMapper categoryMapper;

    /**
     * 获取所有分类（带链接数量）
     */
    public List<ResourceLinkCategory> getAllCategories() {
        return categoryMapper.selectAllWithCount();
    }

    /**
     * 获取所有已通过的链接
     */
    public List<ResourceLink> getAllApprovedLinks() {
        return resourceLinkMapper.selectAllApproved();
    }

    /**
     * 按分类获取链接
     */
    public List<ResourceLink> getLinksByCategoryId(Long categoryId) {
        return resourceLinkMapper.selectByCategoryId(categoryId);
    }

    /**
     * 搜索链接
     */
    public List<ResourceLink> searchLinks(String keyword) {
        return resourceLinkMapper.searchLinks(keyword);
    }

    /**
     * 获取用户提交的链接
     */
    public List<ResourceLink> getUserLinks(Long userId) {
        return resourceLinkMapper.selectByUserId(userId);
    }

    /**
     * 获取待审核的链接
     */
    public List<ResourceLink> getPendingLinks() {
        return resourceLinkMapper.selectPending();
    }

    /**
     * 提交新链接
     */
    @Transactional
    public ResourceLink submitLink(ResourceLink link, Long userId) {
        link.setUserId(userId);
        link.setStatus(0); // 待审核
        link.setIsFeatured(0);
        link.setClickCount(0);
        link.setSortOrder(0);
        this.save(link);
        return link;
    }

    /**
     * 审核链接
     */
    @Transactional
    public boolean reviewLink(Long id, Integer status) {
        ResourceLink link = this.getById(id);
        if (link == null) {
            return false;
        }
        link.setStatus(status);
        return this.updateById(link);
    }

    /**
     * 增加点击次数
     */
    public void incrementClickCount(Long id) {
        resourceLinkMapper.incrementClickCount(id);
    }

    /**
     * 删除链接（仅作者或管理员可删）
     */
    @Transactional
    public boolean deleteLink(Long id, Long userId, boolean isAdmin) {
        ResourceLink link = this.getById(id);
        if (link == null) {
            return false;
        }
        // 检查权限：管理员或作者可删除
        if (!isAdmin && !link.getUserId().equals(userId)) {
            return false;
        }
        return this.removeById(id);
    }

    /**
     * 更新链接（仅作者可编辑，需重新审核）
     */
    @Transactional
    public boolean updateLink(ResourceLink link, Long userId) {
        ResourceLink existing = this.getById(link.getId());
        if (existing == null || !existing.getUserId().equals(userId)) {
            return false;
        }
        // 更新后需要重新审核
        link.setStatus(0);
        return this.updateById(link);
    }
}
