package com.movie.cms.service;

import com.movie.cms.entity.MediaFile;
import com.movie.cms.entity.StorageQuota;
import com.movie.cms.repository.MediaFileRepository;
import com.movie.cms.repository.StorageQuotaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StorageManageService {

    @Autowired
    private StorageQuotaRepository quotaRepository;

    @Autowired
    private MediaFileRepository mediaFileRepository;

    @Autowired
    private StorageService storageService;

    @Value("${storage.local.path:./uploads}")
    private String storagePath;

    @Value("${storage.max-total-size:107374182400}")  // 默认100GB
    private long maxTotalSize;

    @Value("${storage.warning-threshold:0.8}")
    private double warningThreshold;

    /**
     * 获取存储统计信息
     */
    public Map<String, Object> getStorageStats() {
        Map<String, Object> stats = new HashMap<>();

        // 总使用空间
        Long totalUsed = quotaRepository.getTotalUsedSpace();
        totalUsed = totalUsed != null ? totalUsed : 0L;

        // 磁盘实际使用
        File uploadDir = new File(storagePath);
        long diskUsed = calculateDirSize(uploadDir);

        stats.put("totalQuota", maxTotalSize);
        stats.put("totalUsed", totalUsed);
        stats.put("diskUsed", diskUsed);
        stats.put("available", maxTotalSize - totalUsed);
        stats.put("usagePercent", (double) totalUsed / maxTotalSize * 100);
        stats.put("warningThreshold", warningThreshold * 100);
        stats.put("isWarning", (double) totalUsed / maxTotalSize > warningThreshold);

        // 按文件类型统计
        stats.put("fileTypes", getFileTypeStats());

        return stats;
    }

    /**
     * 获取按文件类型的统计
     */
    private Map<String, Map<String, Object>> getFileTypeStats() {
        Map<String, Map<String, Object>> fileTypes = new HashMap<>();

        // 海报（竖版+横版）
        Long posterSize = mediaFileRepository.sumFileSizeByMediaType(MediaFile.MediaType.POSTER_VERTICAL) +
                          mediaFileRepository.sumFileSizeByMediaType(MediaFile.MediaType.POSTER_HORIZONTAL);
        Long posterCount = mediaFileRepository.countByMediaType(MediaFile.MediaType.POSTER_VERTICAL) +
                           mediaFileRepository.countByMediaType(MediaFile.MediaType.POSTER_HORIZONTAL);
        fileTypes.put("posters", createTypeStats("海报", posterSize, posterCount));

        // 剧照
        Long stillSize = mediaFileRepository.sumFileSizeByMediaType(MediaFile.MediaType.STILL);
        Long stillCount = mediaFileRepository.countByMediaType(MediaFile.MediaType.STILL);
        fileTypes.put("stills", createTypeStats("剧照", stillSize, stillCount));

        // 预告片
        Long trailerSize = mediaFileRepository.sumFileSizeByMediaType(MediaFile.MediaType.TRAILER);
        Long trailerCount = mediaFileRepository.countByMediaType(MediaFile.MediaType.TRAILER);
        fileTypes.put("trailers", createTypeStats("预告片", trailerSize, trailerCount));

        // 其他
        Long otherSize = mediaFileRepository.sumFileSizeByMediaType(MediaFile.MediaType.OTHER);
        Long otherCount = mediaFileRepository.countByMediaType(MediaFile.MediaType.OTHER);
        fileTypes.put("others", createTypeStats("其他", otherSize, otherCount));

        return fileTypes;
    }

    private Map<String, Object> createTypeStats(String name, Long size, Long count) {
        Map<String, Object> typeStats = new HashMap<>();
        typeStats.put("name", name);
        typeStats.put("size", size != null ? size : 0L);
        typeStats.put("count", count != null ? count : 0L);
        return typeStats;
    }

    /**
     * 获取用户存储配额
     */
    public StorageQuota getUserQuota(Long userId) {
        return quotaRepository.findByUserId(userId).orElseGet(() -> {
            StorageQuota quota = new StorageQuota();
            quota.setUserId(userId);
            return quotaRepository.save(quota);
        });
    }

    /**
     * 更新用户配额
     */
    @Transactional
    public StorageQuota updateUserQuota(Long userId, Long totalQuota) {
        StorageQuota quota = getUserQuota(userId);
        quota.setTotalQuota(totalQuota);
        return quotaRepository.save(quota);
    }

    /**
     * 增加使用空间
     */
    @Transactional
    public void addUsedSpace(Long userId, Long size) {
        StorageQuota quota = getUserQuota(userId);
        quota.setUsedSpace(quota.getUsedSpace() + size);
        quotaRepository.save(quota);
    }

    /**
     * 减少使用空间
     */
    @Transactional
    public void reduceUsedSpace(Long userId, Long size) {
        StorageQuota quota = getUserQuota(userId);
        quota.setUsedSpace(Math.max(0, quota.getUsedSpace() - size));
        quotaRepository.save(quota);
    }

    /**
     * 检查是否有足够空间
     */
    public boolean hasEnoughSpace(Long userId, Long requiredSize) {
        StorageQuota quota = getUserQuota(userId);
        return quota.getAvailableSpace() >= requiredSize;
    }

    /**
     * 获取用户文件统计
     */
    public Map<String, Object> getUserFileStats(Long userId) {
        List<MediaFile> files = mediaFileRepository.findByMovieIdOrderBySortOrder(userId);

        long imageCount = files.stream().filter(f -> 
            f.getMediaType() == MediaFile.MediaType.STILL || 
            f.getMediaType() == MediaFile.MediaType.POSTER_VERTICAL ||
            f.getMediaType() == MediaFile.MediaType.POSTER_HORIZONTAL
        ).count();

        long videoCount = files.stream().filter(f -> 
            f.getMediaType() == MediaFile.MediaType.TRAILER
        ).count();

        long totalSize = files.stream().mapToLong(f -> f.getFileSize() != null ? f.getFileSize() : 0).sum();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalFiles", files.size());
        stats.put("imageCount", imageCount);
        stats.put("videoCount", videoCount);
        stats.put("totalSize", totalSize);

        return stats;
    }

    /**
     * 定时清理过期的分片文件
     */
    @Scheduled(cron = "0 0 3 * * ?")  // 每天凌晨3点执行
    public void cleanExpiredChunks() {
        File chunksDir = new File(storagePath, "chunks");
        if (chunksDir.exists()) {
            cleanOldFiles(chunksDir, 24 * 60 * 60 * 1000L);  // 清理24小时前的文件
        }
    }

    /**
     * 清理孤立文件（数据库中不存在记录的文件）
     */
    @Transactional
    public int cleanOrphanFiles() {
        // 此功能需要谨慎使用，建议手动触发
        return 0;
    }

    private long calculateDirSize(File dir) {
        long size = 0;
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isFile()) {
                        size += file.length();
                    } else {
                        size += calculateDirSize(file);
                    }
                }
            }
        }
        return size;
    }

    private void cleanOldFiles(File dir, long maxAge) {
        long now = System.currentTimeMillis();
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    cleanOldFiles(file, maxAge);
                    if (file.listFiles() == null || file.listFiles().length == 0) {
                        file.delete();
                    }
                } else if (now - file.lastModified() > maxAge) {
                    file.delete();
                }
            }
        }
    }
}
