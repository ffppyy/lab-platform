package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.TopVenue;
import com.lab.mapper.TopVenueMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 顶刊/顶会配置服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class TopVenueService extends ServiceImpl<TopVenueMapper, TopVenue> {

    /**
     * 判断期刊/会议是否是顶刊
     */
    public boolean isTopVenue(String venueName) {
        if (venueName == null || venueName.isEmpty()) {
            return false;
        }

        // 先尝试精确匹配
        long exactCount = lambdaQuery()
                .eq(TopVenue::getIsActive, true)
                .eq(TopVenue::getName, venueName)
                .count();
        if (exactCount > 0) {
            return true;
        }

        // 模糊匹配：检查 venueName 是否包含任意顶刊名称
        // 例如：venueName="CVPR 2023" 应该匹配 name="CVPR"
        List<TopVenue> allVenues = getAllActive();
        for (TopVenue venue : allVenues) {
            if (venueName.contains(venue.getName())) {
                return true;
            }
        }

        return false;
    }

    /**
     * 根据期刊/会议名称获取顶刊配置
     */
    public TopVenue getByVenueName(String venueName) {
        if (venueName == null || venueName.isEmpty()) {
            return null;
        }

        // 先尝试精确匹配
        TopVenue exact = lambdaQuery()
                .eq(TopVenue::getIsActive, true)
                .eq(TopVenue::getName, venueName)
                .one();
        if (exact != null) {
            return exact;
        }

        // 模糊匹配：返回第一个匹配的顶刊
        List<TopVenue> allVenues = getAllActive();
        for (TopVenue venue : allVenues) {
            if (venueName.contains(venue.getName())) {
                return venue;
            }
        }

        return null;
    }

    /**
     * 获取所有启用的顶刊列表
     */
    public List<TopVenue> getAllActive() {
        return lambdaQuery()
                .eq(TopVenue::getIsActive, true)
                .list();
    }
}
