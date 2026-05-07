package com.movie.cms.service;

import com.movie.cms.entity.MediaFile;
import com.movie.cms.repository.MediaFileRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MediaService {

    @Autowired
    private MediaFileRepository mediaFileRepository;

    @Autowired
    private StorageService storageService;

    @Autowired
    private StorageManageService storageManageService;

    /**
     * 获取电影海报列表
     */
    public List<MediaFile> getPosters(Long movieId) {
        return mediaFileRepository.findByMovieIdAndMediaTypeOrderBySortOrder(movieId, MediaFile.MediaType.POSTER_VERTICAL);
    }

    /**
     * 获取电影剧照列表
     */
    public List<MediaFile> getStills(Long movieId) {
        return mediaFileRepository.findByMovieIdAndMediaTypeOrderBySortOrder(movieId, MediaFile.MediaType.STILL);
    }

    /**
     * 获取电影预告片列表
     */
    public List<MediaFile> getTrailers(Long movieId) {
        return mediaFileRepository.findByMovieIdAndMediaTypeOrderBySortOrder(movieId, MediaFile.MediaType.TRAILER);
    }

    /**
     * 获取电影所有媒体文件
     */
    public List<MediaFile> getAllMedia(Long movieId) {
        return mediaFileRepository.findByMovieIdOrderBySortOrder(movieId);
    }

    /**
     * 按分组获取媒体文件
     */
    public List<MediaFile> getMediaByGroup(Long movieId, String groupName) {
        return mediaFileRepository.findByMovieIdAndGroupNameOrderBySortOrder(movieId, groupName);
    }

    /**
     * 删除媒体文件
     */
    @Transactional
    public void deleteMedia(Long id) {
        MediaFile mediaFile = mediaFileRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Media file not found"));
        
        Long fileSize = mediaFile.getFileSize() != null ? mediaFile.getFileSize() : 0L;
        Long userId = mediaFile.getCreatedBy();
        
        // 删除存储文件
        storageService.delete(mediaFile.getStoragePath());
        if (mediaFile.getThumbnailUrl() != null) {
            String thumbnailPath = mediaFile.getStoragePath()
                    .replaceAll("\\.[^.]+$", "_thumb." + getExtension(mediaFile.getStoragePath()));
            storageService.delete(thumbnailPath);
        }
        
        mediaFileRepository.delete(mediaFile);
        
        // 减少存储配额
        if (userId != null) {
            storageManageService.reduceUsedSpace(userId, fileSize);
        }
    }

    /**
     * 更新媒体文件排序
     */
    @Transactional
    public void updateSort(List<Long> ids) {
        for (int i = 0; i < ids.size(); i++) {
            MediaFile mediaFile = mediaFileRepository.findById(ids.get(i)).orElse(null);
            if (mediaFile != null) {
                mediaFile.setSortOrder(i);
                mediaFileRepository.save(mediaFile);
            }
        }
    }

    /**
     * 更新媒体文件分组
     */
    @Transactional
    public void updateGroup(Long id, String groupName) {
        MediaFile mediaFile = mediaFileRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Media file not found"));
        mediaFile.setGroupName(groupName);
        mediaFileRepository.save(mediaFile);
    }

    /**
     * 获取媒体文件详情
     */
    public MediaFile getMediaDetail(Long id) {
        return mediaFileRepository.findById(id).orElse(null);
    }

    private String getExtension(String path) {
        int lastDot = path.lastIndexOf('.');
        return lastDot > 0 ? path.substring(lastDot + 1) : "";
    }
}
