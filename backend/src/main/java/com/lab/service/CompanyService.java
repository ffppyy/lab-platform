package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Company;
import com.lab.mapper.CompanyMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 企业信息服务
 *
 * @author lab
 */
@Service
public class CompanyService extends ServiceImpl<CompanyMapper, Company> {

    /**
     * 获取所有企业列表
     */
    public List<Company> getAllCompanies() {
        LambdaQueryWrapper<Company> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Company::getIsFamous)
               .orderByDesc(Company::getSortOrder)
               .orderByAsc(Company::getName);
        return list(wrapper);
    }

    /**
     * 获取知名企业列表
     */
    public List<Company> getFamousCompanies() {
        return baseMapper.selectFamousCompanies();
    }

    /**
     * 获取有校友的企业列表(带统计)
     */
    public List<Company> getCompaniesWithAlumniCount() {
        return baseMapper.selectCompaniesWithAlumniCount();
    }

    /**
     * 按名称搜索企业
     */
    public List<Company> searchByName(String keyword) {
        LambdaQueryWrapper<Company> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(Company::getName, keyword)
               .or()
               .like(Company::getNameEn, keyword)
               .orderByDesc(Company::getIsFamous)
               .orderByDesc(Company::getSortOrder);
        return list(wrapper);
    }

    /**
     * 按行业获取企业
     */
    public List<Company> getByIndustry(String industry) {
        LambdaQueryWrapper<Company> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Company::getIndustry, industry)
               .orderByDesc(Company::getSortOrder);
        return list(wrapper);
    }

    /**
     * 按类型获取企业
     */
    public List<Company> getByType(String companyType) {
        LambdaQueryWrapper<Company> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Company::getCompanyType, companyType)
               .orderByDesc(Company::getSortOrder);
        return list(wrapper);
    }
}
