package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.common.Result;
import com.lab.entity.Alumni;
import com.lab.entity.Company;
import com.lab.mapper.AlumniMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 校友信息服务 (名人堂)
 *
 * @author lab
 */
@Service
public class AlumniService extends ServiceImpl<AlumniMapper, Alumni> {

    @Autowired
    private CompanyService companyService;

    /**
     * 分页查询校友列表
     */
    public IPage<Alumni> getAlumniPage(int pageNum, int pageSize,
                                        Integer graduationYear,
                                        Long companyId,
                                        String destinationType,
                                        String highestDegree,
                                        Long groupId,
                                        String keyword) {
        Page<Alumni> page = new Page<>(pageNum, pageSize);
        IPage<Alumni> result = baseMapper.selectAlumniPage(page, graduationYear, companyId,
                destinationType, highestDegree, groupId, keyword);

        // 为每个校友补充企业完整信息
        for (Alumni alumni : result.getRecords()) {
            if (alumni.getCompanyId() != null) {
                Company company = companyService.getById(alumni.getCompanyId());
                if (company != null) {
                    alumni.setCompany(company);
                }
            }
        }

        return result;
    }

    /**
     * 获取校友详情
     */
    @Transactional
    public Alumni getAlumniDetail(Long id) {
        Alumni alumni = baseMapper.selectAlumniDetail(id);
        if (alumni != null) {
            // 增加浏览次数
            baseMapper.incrementViewCount(id);

            // 补充企业信息
            if (alumni.getCompanyId() != null) {
                Company company = companyService.getById(alumni.getCompanyId());
                alumni.setCompany(company);
            }
        }
        return alumni;
    }

    /**
     * 获取精选校友
     */
    public List<Alumni> getFeaturedAlumni(int limit) {
        List<Alumni> alumniList = baseMapper.selectFeaturedAlumni(limit);
        // 补充企业信息
        for (Alumni alumni : alumniList) {
            if (alumni.getCompanyId() != null) {
                Company company = companyService.getById(alumni.getCompanyId());
                if (company != null) {
                    alumni.setCompany(company);
                }
            }
        }
        return alumniList;
    }

    /**
     * 获取统计数据
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 总人数
        LambdaQueryWrapper<Alumni> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Alumni::getIsPublic, 1);
        stats.put("totalCount", count(wrapper));

        // 按毕业年份统计
        stats.put("byYear", baseMapper.countByGraduationYear());

        // 按去向类型统计
        stats.put("byDestination", baseMapper.countByDestinationType());

        // 按企业统计(Top 10)
        stats.put("byCompany", baseMapper.countByCompany(10));

        // 按学历统计
        stats.put("byDegree", baseMapper.countByDegree());

        return stats;
    }

    /**
     * 获取按地点统计数据（用于地图展示）
     */
    public List<Map<String, Object>> getLocationStatistics() {
        return baseMapper.countByLocation();
    }

    /**
     * 获取所有毕业年份(用于筛选)
     */
    public List<Integer> getAllGraduationYears() {
        LambdaQueryWrapper<Alumni> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Alumni::getIsPublic, 1)
               .isNotNull(Alumni::getGraduationYear)
               .select(Alumni::getGraduationYear)
               .groupBy(Alumni::getGraduationYear)
               .orderByDesc(Alumni::getGraduationYear);
        return listObjs(wrapper, obj -> (Integer) obj);
    }

    /**
     * 创建校友记录
     */
    @Transactional
    public Alumni createAlumni(Alumni alumni, Long userId) {
        alumni.setCreatedBy(userId);
        alumni.setIsPublic(1);
        alumni.setViewCount(0);

        // 如果指定了企业ID，同步企业名称
        if (alumni.getCompanyId() != null) {
            Company company = companyService.getById(alumni.getCompanyId());
            if (company != null) {
                alumni.setCompanyName(company.getName());
            }
        }

        save(alumni);
        return alumni;
    }

    /**
     * 更新校友记录
     */
    @Transactional
    public boolean updateAlumni(Alumni alumni) {
        // 如果指定了企业ID，同步企业名称
        if (alumni.getCompanyId() != null) {
            Company company = companyService.getById(alumni.getCompanyId());
            if (company != null) {
                alumni.setCompanyName(company.getName());
            }
        }
        return updateById(alumni);
    }

    /**
     * 按导师团队获取校友
     */
    public List<Alumni> getByGroup(Long groupId) {
        LambdaQueryWrapper<Alumni> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Alumni::getGroupId, groupId)
               .eq(Alumni::getIsPublic, 1)
               .orderByDesc(Alumni::getGraduationYear);
        return list(wrapper);
    }

    /**
     * 按企业获取校友
     */
    public List<Alumni> getByCompany(Long companyId) {
        LambdaQueryWrapper<Alumni> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Alumni::getCompanyId, companyId)
               .eq(Alumni::getIsPublic, 1)
               .orderByDesc(Alumni::getJoinYear);
        return list(wrapper);
    }

    // ================== 认领相关 ==================

    /**
     * 认领校友记录
     */
    @Transactional
    public Result<String> claimAlumni(Long alumniId, Long userId) {
        // 检查校友记录是否存在
        Alumni alumni = getById(alumniId);
        if (alumni == null) {
            return Result.notFound("校友记录不存在");
        }

        // 检查是否已被认领
        if (alumni.getUserId() != null) {
            if (alumni.getUserId().equals(userId)) {
                return Result.error("你已经认领了该记录");
            }
            return Result.error("该记录已被其他用户认领");
        }

        // 检查用户是否已经认领了其他记录
        Alumni existingClaim = getByUserId(userId);
        if (existingClaim != null) {
            return Result.error("你已经认领了其他校友记录，请先取消原有认领");
        }

        // 执行认领
        alumni.setUserId(userId);
        updateById(alumni);

        return Result.success("认领成功");
    }

    /**
     * 取消认领
     */
    @Transactional
    public Result<String> cancelClaim(Long alumniId, Long userId) {
        Alumni alumni = getById(alumniId);
        if (alumni == null) {
            return Result.notFound("校友记录不存在");
        }

        if (alumni.getUserId() == null) {
            return Result.error("该记录未被认领");
        }

        if (!alumni.getUserId().equals(userId)) {
            return Result.error("你不是该记录的认领者，无权取消");
        }

        alumni.setUserId(null);
        updateById(alumni);

        return Result.success("取消认领成功");
    }

    /**
     * 检查认领状态
     */
    public Map<String, Object> checkClaimStatus(Long alumniId, Long userId) {
        Map<String, Object> status = new HashMap<>();
        Alumni alumni = getById(alumniId);

        if (alumni == null) {
            status.put("exists", false);
            return status;
        }

        status.put("exists", true);
        status.put("claimed", alumni.getUserId() != null);
        status.put("claimedByMe", alumni.getUserId() != null && alumni.getUserId().equals(userId));

        return status;
    }

    /**
     * 根据用户ID获取已认领的校友记录
     */
    public Alumni getByUserId(Long userId) {
        LambdaQueryWrapper<Alumni> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Alumni::getUserId, userId);
        return getOne(wrapper);
    }

    /**
     * 获取未认领的校友列表
     */
    public List<Alumni> getUnclaimedAlumni(String name, Integer graduationYear) {
        LambdaQueryWrapper<Alumni> wrapper = new LambdaQueryWrapper<>();
        wrapper.isNull(Alumni::getUserId)
               .eq(Alumni::getIsPublic, 1);

        if (name != null && !name.trim().isEmpty()) {
            wrapper.like(Alumni::getName, name.trim());
        }

        if (graduationYear != null) {
            wrapper.eq(Alumni::getGraduationYear, graduationYear);
        }

        wrapper.orderByDesc(Alumni::getGraduationYear)
               .last("LIMIT 20");

        return list(wrapper);
    }
}
