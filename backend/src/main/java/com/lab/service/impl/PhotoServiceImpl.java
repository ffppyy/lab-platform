package com.lab.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Photo;
import com.lab.mapper.PhotoMapper;
import com.lab.service.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 照片服务实现
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class PhotoServiceImpl extends ServiceImpl<PhotoMapper, Photo> implements PhotoService {

    private final PhotoMapper photoMapper;

    @Override
    public IPage<Photo> getPhotoPage(String category, Integer pageNum, Integer pageSize) {
        Page<Photo> page = new Page<>(pageNum, pageSize);
        return photoMapper.selectPhotoPage(page, category);
    }

    @Override
    public List<Map<String, Object>> getCategoryStats() {
        return photoMapper.countByCategory();
    }

    @Override
    public int countTotal() {
        return photoMapper.countTotal();
    }

    @Override
    public void incrementViewCount(Long photoId) {
        Photo photo = getById(photoId);
        if (photo != null) {
            photo.setViewCount(photo.getViewCount() == null ? 1 : photo.getViewCount() + 1);
            updateById(photo);
        }
    }
}
