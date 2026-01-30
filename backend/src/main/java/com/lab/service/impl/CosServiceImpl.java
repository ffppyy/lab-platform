package com.lab.service.impl;

import com.lab.service.CosService;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.http.HttpProtocol;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.region.Region;
import com.qcloud.cos.transfer.TransferManager;
import com.qcloud.cos.transfer.Upload;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 腾讯云 COS 服务实现
 *
 * @author lab
 */
@Slf4j
@Service
public class CosServiceImpl implements CosService {

    @Value("${cos.client.accessKey:}")
    private String secretId;

    @Value("${cos.client.secretKey:}")
    private String secretKey;

    @Value("${cos.client.region:ap-nanjing}")
    private String region;

    @Value("${cos.client.bucket:}")
    private String bucket;

    private String baseUrl;

    private COSClient cosClient;
    private TransferManager transferManager;
    private ExecutorService executorService;

    @PostConstruct
    public void init() {
        if (secretId != null && !secretId.isEmpty() && secretKey != null && !secretKey.isEmpty()) {
            COSCredentials cred = new BasicCOSCredentials(secretId, secretKey);

            // 优化客户端配置 - 内存优化
            ClientConfig clientConfig = new ClientConfig(new Region(region));
            // 使用 HTTPS
            clientConfig.setHttpProtocol(HttpProtocol.https);
            // 设置连接超时（毫秒）
            clientConfig.setConnectionTimeout(30 * 1000);
            // 设置读取超时（毫秒）
            clientConfig.setSocketTimeout(60 * 1000);
            // 设置最大连接数 - 内存优化: 100 → 20
            clientConfig.setMaxConnectionsCount(20);

            cosClient = new COSClient(cred, clientConfig);

            // 创建线程池用于异步上传 - 内存优化: 4 → 2
            executorService = Executors.newFixedThreadPool(2);
            // 创建 TransferManager 用于高级上传（支持断点续传、分块上传）
            transferManager = new TransferManager(cosClient, executorService);

            // 构建访问URL
            baseUrl = "https://" + bucket + ".cos." + region + ".myqcloud.com";
            log.info("COS client initialized successfully, baseUrl: {}", baseUrl);
        } else {
            log.warn("COS credentials not configured, file upload will be disabled");
        }
    }

    @PreDestroy
    public void destroy() {
        if (transferManager != null) {
            transferManager.shutdownNow(false);
        }
        if (executorService != null) {
            executorService.shutdown();
        }
        if (cosClient != null) {
            cosClient.shutdown();
        }
    }

    @Override
    public String uploadFile(MultipartFile file, String folder) {
        if (cosClient == null) {
            throw new RuntimeException("COS client not initialized");
        }

        try {
            // 生成文件路径
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf(".")) : ".jpg";
            String dateFolder = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            String key = folder + "/" + dateFolder + "/" + UUID.randomUUID().toString() + extension;

            // 上传文件
            InputStream inputStream = file.getInputStream();
            ObjectMetadata metadata = new ObjectMetadata();
            metadata.setContentLength(file.getSize());
            metadata.setContentType(file.getContentType());
            // 设置缓存控制
            metadata.setCacheControl("max-age=31536000");

            PutObjectRequest putRequest = new PutObjectRequest(bucket, key, inputStream, metadata);

            // 使用 TransferManager 进行高级上传（支持分块上传，适合大文件）
            if (transferManager != null && file.getSize() > 5 * 1024 * 1024) {
                // 大于5MB使用分块上传
                Upload upload = transferManager.upload(putRequest);
                upload.waitForCompletion();
            } else {
                // 小文件直接上传
                cosClient.putObject(putRequest);
            }

            log.info("File uploaded successfully: {}", key);
            // 返回访问URL
            return baseUrl + "/" + key;
        } catch (IOException e) {
            log.error("Failed to upload file to COS", e);
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Upload interrupted", e);
            throw new RuntimeException("文件上传被中断");
        }
    }

    @Override
    public String[] uploadImage(MultipartFile file, String folder) {
        // 上传原图
        String originalUrl = uploadFile(file, folder);

        // 生成缩略图URL（使用COS图片处理功能）
        // 腾讯云COS支持在URL后添加参数进行图片处理
        String thumbnailUrl = originalUrl + "?imageMogr2/thumbnail/400x300>";

        return new String[]{originalUrl, thumbnailUrl};
    }

    @Override
    public boolean deleteFile(String fileUrl) {
        if (cosClient == null || fileUrl == null || baseUrl == null || !fileUrl.startsWith(baseUrl)) {
            return false;
        }

        try {
            String key = fileUrl.replace(baseUrl + "/", "");
            cosClient.deleteObject(bucket, key);
            return true;
        } catch (Exception e) {
            log.error("Failed to delete file from COS: {}", fileUrl, e);
            return false;
        }
    }
}
