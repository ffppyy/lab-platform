package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 校友/毕业生信息实体 (名人堂)
 *
 * @author lab
 */
@Data
@TableName("alumni")
@ApiModel(value = "校友信息")
public class Alumni implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("关联用户ID")
    private Long userId;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("头像URL")
    private String avatar;

    @ApiModelProperty("性别: male-男, female-女, unknown-未知")
    private String gender;

    // ========== 学历背景 ==========

    @ApiModelProperty("本科院校")
    private String undergraduateSchool;

    @ApiModelProperty("本科专业")
    private String undergraduateMajor;

    @ApiModelProperty("本科入学年份")
    private Integer undergraduateYear;

    @ApiModelProperty("硕士院校")
    private String masterSchool;

    @ApiModelProperty("硕士专业")
    private String masterMajor;

    @ApiModelProperty("硕士入学年份")
    private Integer masterYear;

    @ApiModelProperty("博士院校")
    private String phdSchool;

    @ApiModelProperty("博士专业")
    private String phdMajor;

    @ApiModelProperty("博士入学年份")
    private Integer phdYear;

    @ApiModelProperty("最高学历: bachelor-本科, master-硕士, phd-博士")
    private String highestDegree;

    // ========== 实验室信息 ==========

    @ApiModelProperty("所属导师团队ID")
    private Long groupId;

    @ApiModelProperty("研究方向")
    private String researchDirection;

    @ApiModelProperty("进入实验室年份")
    private Integer entryYear;

    @ApiModelProperty("毕业年份")
    private Integer graduationYear;

    // ========== 就业去向 ==========

    @ApiModelProperty("就职企业ID")
    private Long companyId;

    @ApiModelProperty("就职企业名称")
    private String companyName;

    @ApiModelProperty("职位")
    private String position;

    @ApiModelProperty("部门")
    private String department;

    @ApiModelProperty("工作地点")
    private String workLocation;

    @ApiModelProperty("入职年份")
    private Integer joinYear;

    @ApiModelProperty("去向类型: industry-企业, academia-学术界, startup-创业, overseas-出国, other-其他")
    private String destinationType;

    // ========== 学术/继续深造 ==========

    @ApiModelProperty("博后机构")
    private String postdocInstitution;

    @ApiModelProperty("任职高校")
    private String facultyInstitution;

    @ApiModelProperty("学术头衔")
    private String facultyTitle;

    // ========== 其他信息 ==========

    @ApiModelProperty("主要成就/荣誉")
    private String achievements;

    @ApiModelProperty("经历分享/心得")
    private String story;

    @ApiModelProperty("联系邮箱")
    private String contactEmail;

    @ApiModelProperty("LinkedIn主页")
    private String linkedin;

    @ApiModelProperty("个人主页")
    private String personalWebsite;

    // ========== 状态控制 ==========

    @ApiModelProperty("是否公开展示")
    private Integer isPublic;

    @ApiModelProperty("是否精选")
    private Integer isFeatured;

    @ApiModelProperty("排序权重")
    private Integer sortOrder;

    @ApiModelProperty("浏览次数")
    private Integer viewCount;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

    @ApiModelProperty("创建者ID")
    private Long createdBy;

    // ========== 关联字段(不在数据库中) ==========

    @TableField(exist = false)
    @ApiModelProperty("企业信息")
    private Company company;

    @TableField(exist = false)
    @ApiModelProperty("导师团队名称")
    private String groupName;

    @TableField(exist = false)
    @ApiModelProperty("导师姓名")
    private String mentorName;
}
