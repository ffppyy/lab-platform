package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.PublicationAuthor;
import com.lab.mapper.PublicationAuthorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * PublicationAuthor Service
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class PublicationAuthorService extends ServiceImpl<PublicationAuthorMapper, PublicationAuthor> {
}
