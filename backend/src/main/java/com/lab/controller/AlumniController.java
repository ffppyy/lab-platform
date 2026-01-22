package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Alumni;
import com.lab.entity.Company;
import com.lab.service.AlumniService;
import com.lab.service.CompanyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 名人堂控制器 - 校友/毕业生去向
 *
 * @author lab
 */
@Api(tags = "名人堂", description = "校友毕业去向展示")
@RestController
@RequestMapping("/alumni")
@RequiredArgsConstructor
@CrossOrigin
public class AlumniController {

    private final AlumniService alumniService;
    private final CompanyService companyService;

    // ================== 校友相关 ==================

    /**
     * 获取校友列表(分页)
     */
    @ApiOperation(value = "获取校友列表")
    @GetMapping("/list")
    public Result<PageResult<Alumni>> getAlumniList(
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "12") Integer pageSize,
            @ApiParam(value = "毕业年份") @RequestParam(required = false) Integer graduationYear,
            @ApiParam(value = "企业ID") @RequestParam(required = false) Long companyId,
            @ApiParam(value = "去向类型") @RequestParam(required = false) String destinationType,
            @ApiParam(value = "最高学历") @RequestParam(required = false) String highestDegree,
            @ApiParam(value = "导师团队ID") @RequestParam(required = false) Long groupId,
            @ApiParam(value = "搜索关键词") @RequestParam(required = false) String keyword) {

        IPage<Alumni> page = alumniService.getAlumniPage(pageNum, pageSize,
                graduationYear, companyId, destinationType, highestDegree, groupId, keyword);

        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 获取校友详情
     */
    @ApiOperation(value = "获取校友详情")
    @GetMapping("/{id}")
    public Result<Alumni> getAlumniDetail(@PathVariable Long id) {
        Alumni alumni = alumniService.getAlumniDetail(id);
        return alumni != null ? Result.success(alumni) : Result.notFound("校友信息不存在");
    }

    /**
     * 获取精选校友
     */
    @ApiOperation(value = "获取精选校友")
    @GetMapping("/featured")
    public Result<List<Alumni>> getFeaturedAlumni(
            @ApiParam(value = "数量限制") @RequestParam(defaultValue = "6") Integer limit) {
        return Result.success(alumniService.getFeaturedAlumni(limit));
    }

    /**
     * 获取统计数据
     */
    @ApiOperation(value = "获取统计数据")
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        return Result.success(alumniService.getStatistics());
    }

    /**
     * 获取按地点统计数据（用于地图展示）
     */
    @ApiOperation(value = "获取按地点统计数据")
    @GetMapping("/location-stats")
    public Result<List<Map<String, Object>>> getLocationStatistics() {
        return Result.success(alumniService.getLocationStatistics());
    }

    /**
     * 获取所有毕业年份(用于筛选)
     */
    @ApiOperation(value = "获取所有毕业年份")
    @GetMapping("/graduation-years")
    public Result<List<Integer>> getGraduationYears() {
        return Result.success(alumniService.getAllGraduationYears());
    }

    /**
     * 按导师团队获取校友
     */
    @ApiOperation(value = "按导师团队获取校友")
    @GetMapping("/group/{groupId}")
    public Result<List<Alumni>> getByGroup(@PathVariable Long groupId) {
        return Result.success(alumniService.getByGroup(groupId));
    }

    /**
     * 按企业获取校友
     */
    @ApiOperation(value = "按企业获取校友")
    @GetMapping("/company/{companyId}")
    public Result<List<Alumni>> getByCompany(@PathVariable Long companyId) {
        return Result.success(alumniService.getByCompany(companyId));
    }

    /**
     * 创建校友记录
     */
    @ApiOperation(value = "创建校友记录")
    @PostMapping
    public Result<Alumni> createAlumni(
            @RequestBody Alumni alumni,
            @RequestParam Long userId) {
        Alumni created = alumniService.createAlumni(alumni, userId);
        return Result.success(created);
    }

    /**
     * 更新校友记录
     */
    @ApiOperation(value = "更新校友记录")
    @PutMapping("/{id}")
    public Result<String> updateAlumni(@PathVariable Long id, @RequestBody Alumni alumni) {
        alumni.setId(id);
        boolean success = alumniService.updateAlumni(alumni);
        return success ? Result.success("更新成功") : Result.error("更新失败");
    }

    /**
     * 删除校友记录
     */
    @ApiOperation(value = "删除校友记录")
    @DeleteMapping("/{id}")
    public Result<String> deleteAlumni(@PathVariable Long id) {
        boolean success = alumniService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    // ================== 认领相关 ==================

    /**
     * 认领校友记录
     */
    @ApiOperation(value = "认领校友记录")
    @PostMapping("/{id}/claim")
    public Result<String> claimAlumni(
            @PathVariable Long id,
            @RequestParam Long userId) {
        return alumniService.claimAlumni(id, userId);
    }

    /**
     * 取消认领
     */
    @ApiOperation(value = "取消认领")
    @DeleteMapping("/{id}/claim")
    public Result<String> cancelClaim(
            @PathVariable Long id,
            @RequestParam Long userId) {
        return alumniService.cancelClaim(id, userId);
    }

    /**
     * 检查认领状态
     */
    @ApiOperation(value = "检查认领状态")
    @GetMapping("/{id}/claim-status")
    public Result<Map<String, Object>> checkClaimStatus(
            @PathVariable Long id,
            @RequestParam Long userId) {
        return Result.success(alumniService.checkClaimStatus(id, userId));
    }

    /**
     * 获取当前用户认领的校友记录
     */
    @ApiOperation(value = "获取我认领的记录")
    @GetMapping("/my-claim")
    public Result<Alumni> getMyClaimedAlumni(@RequestParam Long userId) {
        Alumni alumni = alumniService.getByUserId(userId);
        return alumni != null ? Result.success(alumni) : Result.success(null);
    }

    /**
     * 获取未认领的校友列表(用于匹配)
     */
    @ApiOperation(value = "获取未认领的校友")
    @GetMapping("/unclaimed")
    public Result<List<Alumni>> getUnclaimedAlumni(
            @ApiParam(value = "搜索姓名") @RequestParam(required = false) String name,
            @ApiParam(value = "毕业年份") @RequestParam(required = false) Integer graduationYear) {
        return Result.success(alumniService.getUnclaimedAlumni(name, graduationYear));
    }

    // ================== 企业相关 ==================

    /**
     * 获取所有企业列表
     */
    @ApiOperation(value = "获取企业列表")
    @GetMapping("/company/list")
    public Result<List<Company>> getCompanyList() {
        return Result.success(companyService.getAllCompanies());
    }

    /**
     * 获取知名企业列表
     */
    @ApiOperation(value = "获取知名企业")
    @GetMapping("/company/famous")
    public Result<List<Company>> getFamousCompanies() {
        return Result.success(companyService.getFamousCompanies());
    }

    /**
     * 获取有校友的企业(带统计)
     */
    @ApiOperation(value = "获取有校友的企业")
    @GetMapping("/company/with-alumni")
    public Result<List<Company>> getCompaniesWithAlumni() {
        return Result.success(companyService.getCompaniesWithAlumniCount());
    }

    /**
     * 搜索企业
     */
    @ApiOperation(value = "搜索企业")
    @GetMapping("/company/search")
    public Result<List<Company>> searchCompany(
            @ApiParam(value = "关键词") @RequestParam String keyword) {
        return Result.success(companyService.searchByName(keyword));
    }

    /**
     * 获取企业详情
     */
    @ApiOperation(value = "获取企业详情")
    @GetMapping("/company/{id}")
    public Result<Company> getCompanyDetail(@PathVariable Long id) {
        Company company = companyService.getById(id);
        return company != null ? Result.success(company) : Result.notFound("企业不存在");
    }

    /**
     * 创建企业
     */
    @ApiOperation(value = "创建企业")
    @PostMapping("/company")
    public Result<Company> createCompany(@RequestBody Company company) {
        boolean success = companyService.save(company);
        return success ? Result.success(company) : Result.error("创建失败");
    }

    /**
     * 更新企业
     */
    @ApiOperation(value = "更新企业")
    @PutMapping("/company/{id}")
    public Result<String> updateCompany(@PathVariable Long id, @RequestBody Company company) {
        company.setId(id);
        boolean success = companyService.updateById(company);
        return success ? Result.success("更新成功") : Result.error("更新失败");
    }

    /**
     * 按行业获取企业
     */
    @ApiOperation(value = "按行业获取企业")
    @GetMapping("/company/industry/{industry}")
    public Result<List<Company>> getByIndustry(@PathVariable String industry) {
        return Result.success(companyService.getByIndustry(industry));
    }

    /**
     * 按类型获取企业
     */
    @ApiOperation(value = "按类型获取企业")
    @GetMapping("/company/type/{companyType}")
    public Result<List<Company>> getByType(@PathVariable String companyType) {
        return Result.success(companyService.getByType(companyType));
    }
}
