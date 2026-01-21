package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.Company;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 企业信息Mapper
 *
 * @author lab
 */
@Mapper
public interface CompanyMapper extends BaseMapper<Company> {

    /**
     * 获取有校友的企业列表(带校友数量统计)
     */
    @Select("SELECT c.*, COUNT(a.id) as alumni_count " +
            "FROM company c " +
            "LEFT JOIN alumni a ON c.id = a.company_id AND a.is_public = 1 " +
            "GROUP BY c.id " +
            "HAVING alumni_count > 0 " +
            "ORDER BY alumni_count DESC, c.sort_order DESC")
    List<Company> selectCompaniesWithAlumniCount();

    /**
     * 获取知名企业列表
     */
    @Select("SELECT * FROM company WHERE is_famous = 1 ORDER BY sort_order DESC")
    List<Company> selectFamousCompanies();
}
