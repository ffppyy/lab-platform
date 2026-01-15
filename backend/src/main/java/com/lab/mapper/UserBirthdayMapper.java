package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.UserBirthday;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户生日Mapper
 *
 * @author lab
 */
@Mapper
public interface UserBirthdayMapper extends BaseMapper<UserBirthday> {

    /**
     * 获取今日寿星列表
     */
    @Select("SELECT * FROM user_birthday WHERE MONTH(CURDATE()) = birthday_month AND DAY(CURDATE()) = birthday_day AND is_public = 1")
    List<UserBirthday> getTodayBirthdays();
}
