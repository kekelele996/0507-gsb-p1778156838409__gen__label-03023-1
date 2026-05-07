package com.movie.cms.service.impl;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.movie.cms.service.StorageService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

@Service
@ConditionalOnProperty(name = "storage.type", havingValue = "oss")
public class OssStorageService implements StorageService {

    @Value("${storage.oss.endpoint}")
    private String endpoint;

    @Value("${storage.oss.access-key-id}")
    private String accessKeyId;

    @Value("${storage.oss.access-key-secret}")
    private String accessKeySecret;

    @Value("${storage.oss.bucket-name}")
    private String bucketName;

    @Value("${storage.oss.url-prefix}")
    private String urlPrefix;

    @Value("${storage.cdn.enabled:false}")
    private boolean cdnEnabled;

    @Value("${storage.cdn.domain:}")
    private String cdnDomain;

    private OSS ossClient;

    @PostConstruct
    public void init() {
        ossClient = new OSSClientBuilder().build(endpoint, accessKeyId, accessKeySecret);
    }

    @PreDestroy
    public void destroy() {
        if (ossClient != null) {
            ossClient.shutdown();
        }
    }

    @Override
    public String store(MultipartFile file, String path) {
        try {
            ossClient.putObject(bucketName, path, file.getInputStream());
            return path;
        } catch (Exception e) {
            throw new RuntimeException("OSS上传失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String store(InputStream inputStream, String path, String contentType) {
        try {
            ossClient.putObject(bucketName, path, inputStream);
            return path;
        } catch (Exception e) {
            throw new RuntimeException("OSS上传失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String path) {
        try {
            ossClient.deleteObject(bucketName, path);
        } catch (Exception e) {
            throw new RuntimeException("OSS删除失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String getUrl(String path) {
        // 如果启用CDN，返回CDN域名的URL
        if (cdnEnabled && cdnDomain != null && !cdnDomain.isEmpty()) {
            return cdnDomain + "/" + path;
        }
        return urlPrefix + "/" + path;
    }

    /**
     * 获取CDN加速URL
     */
    public String getCdnUrl(String path) {
        if (cdnDomain != null && !cdnDomain.isEmpty()) {
            return cdnDomain + "/" + path;
        }
        return getUrl(path);
    }

    @Override
    public byte[] getFile(String path) {
        try (InputStream is = ossClient.getObject(bucketName, path).getObjectContent();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = is.read(buffer)) != -1) {
                baos.write(buffer, 0, len);
            }
            return baos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("OSS文件读取失败: " + e.getMessage(), e);
        }
    }
}
