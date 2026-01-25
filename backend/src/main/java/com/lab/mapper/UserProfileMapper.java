package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.UserProfile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户资料Mapper
 *
 * @author lab
 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {

    /**
     * 获取今日寿星列表（根据 birthday 字段的月日匹配）
     */
    @Select("SELECT up.*, u.username, u.nickname, u.real_name " +
            "FROM user_profile up " +
            "LEFT JOIN user u ON up.user_id = u.id " +
            "WHERE up.birthday IS NOT NULL " +
            "AND MONTH(up.birthday) = MONTH(CURDATE()) " +
            "AND DAY(up.birthday) = DAY(CURDATE())")
    List<UserProfile> getTodayBirthdays();
}
