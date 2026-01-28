package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.dto.UserPublicationDTO;
import com.lab.entity.Publication;
import com.lab.entity.UserPublication;
import com.lab.entity.UserProfile;
import com.lab.mapper.PublicationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 论文/成果服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class PublicationService extends ServiceImpl<PublicationMapper, Publication> {

    private final UserPublicationService userPublicationService;
    private final UserProfileService userProfileService;

    /**
     * 分页查询论文
     */
    public IPage<Publication> getPublicationPage(Integer pageNum, Integer pageSize, Integer year, String type, String keyword) {
        Page<Publication> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<Publication> wrapper = new LambdaQueryWrapper<>();

        // 年份筛选
        if (year != null) {
            wrapper.apply("YEAR(publication_date) = {0}", year);
        }

        // 类型筛选
        if (type != null && !type.trim().isEmpty()) {
            wrapper.eq(Publication::getType, type);
        }

        // 关键词搜索
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w
                .like(Publication::getTitle, kw)
                .or()
                .like(Publication::getAuthors, kw)
                .or()
                .like(Publication::getVenue, kw)
                .or()
                .like(Publication::getAbstractContent, kw)
            );
        }

        // 排序
        wrapper.orderByDesc(Publication::getPublicationDate);

        return this.page(page, wrapper);
    }

    /**
     * 分页查询论文（向后兼容）
     */
    public IPage<Publication> getPublicationPage(Integer pageNum, Integer pageSize) {
        return getPublicationPage(pageNum, pageSize, null, null, null);
    }

    /**
     * 获取用户论文
     */
    public IPage<UserPublicationDTO> getUserPublications(Long userId, Integer pageNum, Integer pageSize) {
        // 先获取用户关联的论文ID列表
        List<UserPublication> userPublications = userPublicationService.getUserPublications(userId);

        if (userPublications.isEmpty()) {
            // 返回空结果
            Page<UserPublicationDTO> emptyPage = new Page<>(pageNum, pageSize);
            return emptyPage;
        }

        List<Long> publicationIds = userPublications.stream()
                .map(UserPublication::getPublicationId)
                .collect(Collectors.toList());

        // 查询这些论文的详细信息
        Page<Publication> page = new Page<>(pageNum, pageSize);
        IPage<Publication> result = lambdaQuery()
                .in(Publication::getId, publicationIds)
                .orderByDesc(Publication::getPublicationDate)
                .page(page);

        // 转换为UserPublicationDTO并添加用户关联信息
        Map<Long, UserPublication> userPubMap = userPublications.stream()
                .collect(Collectors.toMap(UserPublication::getPublicationId, up -> up));

        List<UserPublicationDTO> dtoList = new ArrayList<>();
        for (Publication pub : result.getRecords()) {
            UserPublication up = userPubMap.get(pub.getId());
            if (up != null) {
                UserPublicationDTO dto = new UserPublicationDTO();
                // 复制Publication的所有字段到DTO
                dto.setId(pub.getId());
                dto.setTitle(pub.getTitle());
                dto.setAuthors(pub.getAuthors());
                dto.setAbstractContent(pub.getAbstractContent());
                dto.setVenue(pub.getVenue());
                dto.setPublicationDate(pub.getPublicationDate());
                dto.setDoi(pub.getDoi());
                dto.setArxivId(pub.getArxivId());
                dto.setCitationCount(pub.getCitationCount());
                dto.setPdfUrl(pub.getPdfUrl());
                dto.setCodeUrl(pub.getCodeUrl());
                dto.setDatasetUrl(pub.getDatasetUrl());
                dto.setProjectUrl(pub.getProjectUrl());
                dto.setType(pub.getType());
                dto.setStatus(pub.getStatus());
                dto.setKeywords(pub.getKeywords());
                dto.setCreatedAt(pub.getCreatedAt());
                dto.setUpdatedAt(pub.getUpdatedAt());

                // 添加用户特定信息
                dto.setAuthorOrder(up.getAuthorOrder());
                dto.setIsFirstAuthor(up.getIsFirstAuthor());
                dto.setIsCorrespondingAuthor(up.getIsCorrespondingAuthor());
                dto.setContributionType(up.getContributionType());

                dtoList.add(dto);
            }
        }

        // 创建DTO分页结果
        Page<UserPublicationDTO> dtoPage = new Page<>(pageNum, pageSize, result.getTotal());
        dtoPage.setRecords(dtoList);
        return dtoPage;
    }

    /**
     * 获取团队的论文成果
     */
    public List<Publication> getGroupPublications(Long groupId) {
        // 1. 获取团队所有成员的ID
        LambdaQueryWrapper<UserProfile> userProfileWrapper = new LambdaQueryWrapper<>();
        userProfileWrapper.eq(UserProfile::getGroupId, groupId);
        List<UserProfile> userProfiles = userProfileService.list(userProfileWrapper);

        if (userProfiles.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> userIds = userProfiles.stream()
                .map(UserProfile::getUserId)
                .collect(Collectors.toList());

        // 2. 获取这些成员认领的所有论文ID
        LambdaQueryWrapper<UserPublication> userPubWrapper = new LambdaQueryWrapper<>();
        userPubWrapper.in(UserPublication::getUserId, userIds);
        List<UserPublication> userPublications = userPublicationService.list(userPubWrapper);

        if (userPublications.isEmpty()) {
            return new ArrayList<>();
        }

        // 3. 提取论文ID并去重
        List<Long> publicationIds = userPublications.stream()
                .map(UserPublication::getPublicationId)
                .distinct()
                .collect(Collectors.toList());

        // 4. 查询论文详情并按发表日期降序排列
        return lambdaQuery()
                .in(Publication::getId, publicationIds)
                .orderByDesc(Publication::getPublicationDate)
                .list();
    }

    /**
     * 根据DOI获取论文
     */
    public Publication getByDoi(String doi) {
        if (doi == null || doi.trim().isEmpty()) {
            return null;
        }

        return lambdaQuery()
                .eq(Publication::getDoi, doi.trim())
                .one();
    }
}
