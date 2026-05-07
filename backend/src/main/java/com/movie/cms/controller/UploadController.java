package com.movie.cms.controller;

import com.movie.cms.dto.ApiResponse;
import com.movie.cms.dto.ChunkUploadRequest;
import com.movie.cms.dto.UploadResult;
import com.movie.cms.entity.MediaFile;
import com.movie.cms.security.SecurityUtils;
import com.movie.cms.service.StorageService;
import com.movie.cms.service.UploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/upload")
@CrossOrigin(origins = "*")
public class UploadController {

    @Autowired
    private UploadService uploadService;

    @Autowired
    private StorageService storageService;

    /**
     * 上传图片
     */
    @PostMapping("/image")
    public ApiResponse<UploadResult> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long movieId,
            @RequestParam(defaultValue = "STILL") String mediaType) throws IOException {
        Long userId = SecurityUtils.getCurrentUserId();
        MediaFile.MediaType type = MediaFile.MediaType.valueOf(mediaType);
        UploadResult result = uploadService.uploadImage(file, movieId, type, userId);
        return ApiResponse.success(result);
    }

    /**
     * 上传视频
     */
    @PostMapping("/video")
    public ApiResponse<UploadResult> uploadVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long movieId) throws IOException {
        Long userId = SecurityUtils.getCurrentUserId();
        UploadResult result = uploadService.uploadVideo(file, movieId, userId);
        return ApiResponse.success(result);
    }

    /**
     * 上传缩略图（不创建媒体记录，只返回URL）
     */
    @PostMapping("/thumbnail")
    public ApiResponse<Map<String, String>> uploadThumbnail(
            @RequestParam("file") MultipartFile file) throws IOException {
        String url = uploadService.uploadThumbnailOnly(file);
        return ApiResponse.success(Map.of("url", url));
    }

    /**
     * 批量上传图片
     */
    @PostMapping("/batch")
    public ApiResponse<List<UploadResult>> batchUpload(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam(required = false) Long movieId,
            @RequestParam(defaultValue = "STILL") String mediaType) throws IOException {
        Long userId = SecurityUtils.getCurrentUserId();
        MediaFile.MediaType type = MediaFile.MediaType.valueOf(mediaType);
        List<UploadResult> results = uploadService.batchUploadImages(files, movieId, type, userId);
        return ApiResponse.success(results);
    }

    /**
     * 分片上传初始化
     */
    @PostMapping("/chunk/init")
    public ApiResponse<Map<String, Object>> initChunkUpload(@RequestBody Map<String, Object> request) {
        String fileHash = (String) request.get("fileHash");
        String fileName = (String) request.get("fileName");
        Integer totalChunks = (Integer) request.get("totalChunks");
        Long totalSize = ((Number) request.get("totalSize")).longValue();
        
        Map<String, Object> result = uploadService.initChunkUpload(fileHash, fileName, totalChunks, totalSize);
        return ApiResponse.success(result);
    }

    /**
     * 上传分片
     */
    @PostMapping("/chunk")
    public ApiResponse<Map<String, Object>> uploadChunk(
            @RequestParam("chunk") MultipartFile chunk,
            @RequestParam String fileHash,
            @RequestParam String fileName,
            @RequestParam Integer chunkIndex,
            @RequestParam Integer totalChunks,
            @RequestParam Long totalSize) throws IOException {
        
        ChunkUploadRequest request = new ChunkUploadRequest();
        request.setChunk(chunk);
        request.setFileHash(fileHash);
        request.setFileName(fileName);
        request.setChunkIndex(chunkIndex);
        request.setTotalChunks(totalChunks);
        request.setTotalSize(totalSize);
        
        Map<String, Object> result = uploadService.uploadChunk(request);
        return ApiResponse.success(result);
    }

    /**
     * 合并分片
     */
    @PostMapping("/chunk/merge")
    public ApiResponse<UploadResult> mergeChunks(@RequestBody Map<String, Object> request) throws IOException {
        String fileHash = (String) request.get("fileHash");
        String fileName = (String) request.get("fileName");
        Long movieId = request.get("movieId") != null ? ((Number) request.get("movieId")).longValue() : null;
        Long userId = SecurityUtils.getCurrentUserId();
        
        // 从前端获取视频信息
        Long duration = request.get("duration") != null ? ((Number) request.get("duration")).longValue() : null;
        Integer width = request.get("width") != null ? ((Number) request.get("width")).intValue() : null;
        Integer height = request.get("height") != null ? ((Number) request.get("height")).intValue() : null;
        String thumbnailUrl = (String) request.get("thumbnailUrl");
        
        UploadResult result = uploadService.mergeChunks(fileHash, fileName, movieId, userId, duration, width, height, thumbnailUrl);
        return ApiResponse.success(result);
    }
}
