package com.lab.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 腾讯云 COS 服务接口
 *
 * @author lab
 */
public interface CosService {

    /**
     * 上传文件
     *
     * @param file     文件
     * @param folder   文件夹路径
     * @return 文件访问URL
     */
    String uploadFile(MultipartFile file, String folder);

    /**
     * 上传图片并生成缩略图
     *
     * @param file     图片文件
     * @param folder   文件夹路径
     * @return 包含原图和缩略图URL的数组 [originalUrl, thumbnailUrl]
     */
    String[] uploadImage(MultipartFile file, String folder);

    /**
     * 删除文件
     *
     * @param fileUrl 文件URL
     * @return 是否删除成功
     */
    boolean deleteFile(String fileUrl);
}
