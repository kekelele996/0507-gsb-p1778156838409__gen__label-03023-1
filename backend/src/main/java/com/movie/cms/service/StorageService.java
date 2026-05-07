package com.movie.cms.service;

import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;

public interface StorageService {
    String store(MultipartFile file, String path);
    String store(InputStream inputStream, String path, String contentType);
    void delete(String path);
    String getUrl(String path);
    byte[] getFile(String path);
}
