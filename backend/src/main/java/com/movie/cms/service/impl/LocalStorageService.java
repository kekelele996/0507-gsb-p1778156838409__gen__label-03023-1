package com.movie.cms.service.impl;

import com.movie.cms.service.StorageService;
import org.apache.commons.io.FileUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
@ConditionalOnProperty(name = "storage.type", havingValue = "local", matchIfMissing = true)
public class LocalStorageService implements StorageService {

    @Value("${storage.local.path}")
    private String storagePath;

    @Value("${storage.local.url-prefix}")
    private String urlPrefix;

    @Value("${storage.cdn.enabled:false}")
    private boolean cdnEnabled;

    @Value("${storage.cdn.domain:}")
    private String cdnDomain;

    @Override
    public String store(MultipartFile file, String path) {
        try {
            Path targetPath = Paths.get(storagePath, path);
            Files.createDirectories(targetPath.getParent());
            file.transferTo(targetPath.toFile());
            return path;
        } catch (IOException e) {
            throw new RuntimeException("文件存储失败: " + e.getMessage(), e);
        }
    }

    @Override
    public String store(InputStream inputStream, String path, String contentType) {
        try {
            Path targetPath = Paths.get(storagePath, path);
            Files.createDirectories(targetPath.getParent());
            FileUtils.copyInputStreamToFile(inputStream, targetPath.toFile());
            return path;
        } catch (IOException e) {
            throw new RuntimeException("文件存储失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String path) {
        try {
            Files.deleteIfExists(Paths.get(storagePath, path));
        } catch (IOException e) {
            throw new RuntimeException("文件删除失败: " + e.getMessage(), e);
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
        try {
            Path targetPath = Paths.get(storagePath, path);
            if (!Files.exists(targetPath)) {
                throw new RuntimeException("文件不存在: " + path);
            }
            return Files.readAllBytes(targetPath);
        } catch (IOException e) {
            throw new RuntimeException("文件读取失败: " + e.getMessage(), e);
        }
    }
}
