package com.movie.cms.service;

import com.movie.cms.dto.ChunkUploadRequest;
import com.movie.cms.dto.UploadResult;
import com.movie.cms.entity.MediaFile;
import com.movie.cms.entity.UploadChunk;
import com.movie.cms.repository.MediaFileRepository;
import com.movie.cms.repository.UploadChunkRepository;
import org.apache.commons.io.FilenameUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class UploadService {

    @Autowired
    private StorageService storageService;

    @Autowired
    private ImageProcessService imageProcessService;

    @Autowired
    private VideoProcessService videoProcessService;

    @Autowired
    private StorageManageService storageManageService;

    @Autowired
    private MediaFileRepository mediaFileRepository;

    @Autowired
    private UploadChunkRepository chunkRepository;

    @Value("${storage.local.path:./uploads}")
    private String storagePath;

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("jpg", "jpeg", "png", "gif", "webp");
    private static final Set<String> ALLOWED_VIDEO_TYPES = Set.of("mp4", "avi", "mov", "mkv", "webm");

    /**
     * 只上传缩略图，不创建媒体记录
     */
    public String uploadThumbnailOnly(MultipartFile file) throws IOException {
        String extension = FilenameUtils.getExtension(file.getOriginalFilename());
        if (extension == null || extension.isEmpty()) {
            extension = "jpg";
        }
        extension = extension.toLowerCase();
        String path = generateStoragePath("thumbnails", extension);
        storageService.store(file, path);
        return storageService.getUrl(path);
    }

    /**
     * 上传图片
     */
    @Transactional
    public UploadResult uploadImage(MultipartFile file, Long movieId, MediaFile.MediaType mediaType, Long userId) throws IOException {
        validateImageFile(file);

        // 检查存储配额
        if (!storageManageService.hasEnoughSpace(userId, file.getSize())) {
            throw new RuntimeException("存储空间不足，请清理文件后重试");
        }

        String extension = FilenameUtils.getExtension(file.getOriginalFilename()).toLowerCase();
        String storagePath = generateStoragePath("images", extension);

        // 处理图片（去除EXIF、添加水印）
        byte[] processedImage = imageProcessService.processImage(file.getInputStream(), extension, true);
        storageService.store(new ByteArrayInputStream(processedImage), storagePath, file.getContentType());

        // 生成缩略图
        Map<String, byte[]> thumbnails = imageProcessService.generateThumbnails(
                new ByteArrayInputStream(processedImage), extension);
        String thumbnailPath = storagePath.replace("." + extension, "_thumb." + extension);
        storageService.store(new ByteArrayInputStream(thumbnails.get("medium")), thumbnailPath, file.getContentType());

        // 获取图片尺寸
        int[] dimensions = imageProcessService.getImageDimensions(new ByteArrayInputStream(processedImage));

        // 保存媒体文件记录
        MediaFile mediaFile = new MediaFile();
        mediaFile.setMovieId(movieId);
        mediaFile.setMediaType(mediaType);
        mediaFile.setOriginalName(file.getOriginalFilename());
        mediaFile.setStoragePath(storagePath);
        mediaFile.setUrl(storageService.getUrl(storagePath));
        mediaFile.setThumbnailUrl(storageService.getUrl(thumbnailPath));
        mediaFile.setFileSize(file.getSize());
        mediaFile.setMimeType(file.getContentType());
        mediaFile.setWidth(dimensions[0]);
        mediaFile.setHeight(dimensions[1]);
        mediaFile.setProcessStatus(MediaFile.ProcessStatus.COMPLETED);
        mediaFile.setCreatedBy(userId);
        mediaFileRepository.save(mediaFile);

        // 更新存储配额
        storageManageService.addUsedSpace(userId, file.getSize());

        return UploadResult.builder()
                .fileId(mediaFile.getId())
                .url(mediaFile.getUrl())
                .thumbnailUrl(mediaFile.getThumbnailUrl())
                .originalName(file.getOriginalFilename())
                .fileSize(file.getSize())
                .width(dimensions[0])
                .height(dimensions[1])
                .build();
    }

    /**
     * 上传视频
     */
    @Transactional
    public UploadResult uploadVideo(MultipartFile file, Long movieId, Long userId) throws IOException {
        validateVideoFile(file);

        // 检查存储配额
        if (!storageManageService.hasEnoughSpace(userId, file.getSize())) {
            throw new RuntimeException("存储空间不足，请清理文件后重试");
        }

        String extension = FilenameUtils.getExtension(file.getOriginalFilename()).toLowerCase();
        String storagePath = generateStoragePath("videos", extension);

        // 存储视频
        storageService.store(file, storagePath);

        // 保存媒体文件记录
        MediaFile mediaFile = new MediaFile();
        mediaFile.setMovieId(movieId);
        mediaFile.setMediaType(MediaFile.MediaType.TRAILER);
        mediaFile.setOriginalName(file.getOriginalFilename());
        mediaFile.setStoragePath(storagePath);
        mediaFile.setUrl(storageService.getUrl(storagePath));
        mediaFile.setFileSize(file.getSize());
        mediaFile.setMimeType(file.getContentType());
        mediaFile.setProcessStatus(MediaFile.ProcessStatus.PENDING);
        mediaFile.setCreatedBy(userId);
        mediaFileRepository.save(mediaFile);

        // 更新存储配额
        storageManageService.addUsedSpace(userId, file.getSize());

        // 异步处理视频
        videoProcessService.processVideoAsync(mediaFile.getId(), storagePath);

        return UploadResult.builder()
                .fileId(mediaFile.getId())
                .url(mediaFile.getUrl())
                .originalName(file.getOriginalFilename())
                .fileSize(file.getSize())
                .build();
    }

    /**
     * 分片上传初始化
     */
    public Map<String, Object> initChunkUpload(String fileHash, String fileName, Integer totalChunks, Long totalSize) {
        List<UploadChunk> existingChunks = chunkRepository.findByFileHash(fileHash);
        List<Integer> uploadedChunks = new ArrayList<>();

        for (UploadChunk chunk : existingChunks) {
            if (chunk.getUploaded()) {
                uploadedChunks.add(chunk.getChunkIndex());
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("fileHash", fileHash);
        result.put("uploadedChunks", uploadedChunks);
        result.put("needUpload", uploadedChunks.size() < totalChunks);
        return result;
    }

    /**
     * 上传分片
     */
    @Transactional
    public Map<String, Object> uploadChunk(ChunkUploadRequest request) throws IOException {
        String chunkPath = "chunks/" + request.getFileHash() + "/" + request.getChunkIndex();
        storageService.store(request.getChunk(), chunkPath);

        UploadChunk chunk = chunkRepository.findByFileHashAndChunkIndex(
                request.getFileHash(), request.getChunkIndex());
        if (chunk == null) {
            chunk = new UploadChunk();
            chunk.setFileHash(request.getFileHash());
            chunk.setChunkIndex(request.getChunkIndex());
            chunk.setTotalChunks(request.getTotalChunks());
        }
        chunk.setChunkPath(chunkPath);
        chunk.setChunkSize((long) request.getChunk().getSize());
        chunk.setUploaded(true);
        chunkRepository.save(chunk);

        // 检查是否所有分片都已上传
        long uploadedCount = chunkRepository.countByFileHashAndUploadedTrue(request.getFileHash());
        boolean completed = uploadedCount >= request.getTotalChunks();

        Map<String, Object> result = new HashMap<>();
        result.put("chunkIndex", request.getChunkIndex());
        result.put("uploaded", true);
        result.put("completed", completed);
        return result;
    }

    /**
     * 合并分片
     */
    @Transactional
    public UploadResult mergeChunks(String fileHash, String fileName, Long movieId, Long userId,
                                     Long duration, Integer width, Integer height, String thumbnailUrl) throws IOException {
        List<UploadChunk> chunks = chunkRepository.findByFileHash(fileHash);
        chunks.sort(Comparator.comparingInt(UploadChunk::getChunkIndex));

        String extension = FilenameUtils.getExtension(fileName).toLowerCase();
        String targetPath = generateStoragePath("videos", extension);
        Path targetFile = Paths.get(storagePath, targetPath);
        Files.createDirectories(targetFile.getParent());

        // 合并分片
        try (OutputStream os = new FileOutputStream(targetFile.toFile())) {
            for (UploadChunk chunk : chunks) {
                byte[] chunkData = storageService.getFile(chunk.getChunkPath());
                os.write(chunkData);
            }
        }

        // 清理分片
        for (UploadChunk chunk : chunks) {
            storageService.delete(chunk.getChunkPath());
        }
        chunkRepository.deleteByFileHash(fileHash);

        // 保存媒体文件记录
        MediaFile mediaFile = new MediaFile();
        mediaFile.setMovieId(movieId);
        mediaFile.setMediaType(MediaFile.MediaType.TRAILER);
        mediaFile.setOriginalName(fileName);
        mediaFile.setStoragePath(targetPath);
        mediaFile.setUrl(storageService.getUrl(targetPath));
        mediaFile.setFileSize(Files.size(targetFile));
        mediaFile.setMimeType("video/" + extension);
        
        // 使用前端传来的视频信息
        if (duration != null) mediaFile.setDuration(duration);
        if (width != null) mediaFile.setWidth(width);
        if (height != null) mediaFile.setHeight(height);
        if (thumbnailUrl != null) mediaFile.setThumbnailUrl(thumbnailUrl);
        
        mediaFile.setProcessStatus(MediaFile.ProcessStatus.COMPLETED);
        mediaFile.setCreatedBy(userId);
        mediaFileRepository.save(mediaFile);

        // 更新存储配额
        storageManageService.addUsedSpace(userId, mediaFile.getFileSize());

        return UploadResult.builder()
                .fileId(mediaFile.getId())
                .url(mediaFile.getUrl())
                .originalName(fileName)
                .fileSize(mediaFile.getFileSize())
                .build();
    }

    /**
     * 批量上传图片
     */
    @Transactional
    public List<UploadResult> batchUploadImages(MultipartFile[] files, Long movieId, 
                                                 MediaFile.MediaType mediaType, Long userId) throws IOException {
        List<UploadResult> results = new ArrayList<>();
        for (MultipartFile file : files) {
            results.add(uploadImage(file, movieId, mediaType, userId));
        }
        return results;
    }

    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的图片文件");
        }
        String extension = FilenameUtils.getExtension(file.getOriginalFilename());
        if (extension == null || extension.isEmpty()) {
            throw new IllegalArgumentException("无法识别文件格式，请确保文件有正确的扩展名");
        }
        extension = extension.toLowerCase();
        if (!ALLOWED_IMAGE_TYPES.contains(extension)) {
            throw new IllegalArgumentException("不支持的图片格式: " + extension + "，支持的格式: JPG, JPEG, PNG, GIF, WebP");
        }
        // 检查文件大小 (50MB)
        if (file.getSize() > 50 * 1024 * 1024) {
            throw new IllegalArgumentException("图片文件过大，最大支持 50MB");
        }
    }

    private void validateVideoFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要上传的视频文件");
        }
        String extension = FilenameUtils.getExtension(file.getOriginalFilename());
        if (extension == null || extension.isEmpty()) {
            throw new IllegalArgumentException("无法识别文件格式，请确保文件有正确的扩展名");
        }
        extension = extension.toLowerCase();
        if (!ALLOWED_VIDEO_TYPES.contains(extension)) {
            throw new IllegalArgumentException("不支持的视频格式: " + extension + "，支持的格式: MP4, AVI, MOV, MKV, WebM");
        }
        // 检查文件大小 (2GB)
        if (file.getSize() > 2L * 1024 * 1024 * 1024) {
            throw new IllegalArgumentException("视频文件过大，最大支持 2GB");
        }
    }

    private String generateStoragePath(String type, String extension) {
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String fileName = UUID.randomUUID().toString() + "." + extension;
        return type + "/" + datePath + "/" + fileName;
    }
}
