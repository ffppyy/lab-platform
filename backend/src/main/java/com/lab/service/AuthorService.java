package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Author;
import com.lab.mapper.AuthorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Author Service
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class AuthorService extends ServiceImpl<AuthorMapper, Author> {
}
