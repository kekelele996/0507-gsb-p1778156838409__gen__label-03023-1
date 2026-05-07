package com.movie.cms.controller;

import com.movie.cms.dto.ApiResponse;
import com.movie.cms.entity.StorageQuota;
import com.movie.cms.security.SecurityUtils;
import com.movie.cms.service.StorageManageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/storage")
@CrossOrigin(origins = "*")
public class StorageController {

    @Autowired
    private StorageManageService storageManageService;

    /**
     * 获取存储统计（管理员）
     */
    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Map<String, Object>> getStorageStats() {
        return ApiResponse.success(storageManageService.getStorageStats());
    }

    /**
     * 获取当前用户配额
     */
    @GetMapping("/quota")
    public ApiResponse<StorageQuota> getMyQuota() {
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(storageManageService.getUserQuota(userId));
    }

    /**
     * 获取指定用户配额（管理员）
     */
    @GetMapping("/quota/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<StorageQuota> getUserQuota(@PathVariable Long userId) {
        return ApiResponse.success(storageManageService.getUserQuota(userId));
    }

    /**
     * 更新用户配额（管理员）
     */
    @PutMapping("/quota/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<StorageQuota> updateUserQuota(
            @PathVariable Long userId,
            @RequestBody Map<String, Long> request) {
        Long totalQuota = request.get("totalQuota");
        return ApiResponse.success(storageManageService.updateUserQuota(userId, totalQuota));
    }

    /**
     * 获取用户文件统计
     */
    @GetMapping("/files/stats")
    public ApiResponse<Map<String, Object>> getMyFileStats() {
        Long userId = SecurityUtils.getCurrentUserId();
        return ApiResponse.success(storageManageService.getUserFileStats(userId));
    }

    /**
     * 手动清理过期分片（管理员）
     */
    @PostMapping("/cleanup/chunks")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> cleanupChunks() {
        storageManageService.cleanExpiredChunks();
        return ApiResponse.success("清理完成");
    }
}
