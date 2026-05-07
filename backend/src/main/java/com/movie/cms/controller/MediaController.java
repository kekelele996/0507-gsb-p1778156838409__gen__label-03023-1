package com.movie.cms.controller;

import com.movie.cms.dto.ApiResponse;
import com.movie.cms.dto.UploadResult;
import com.movie.cms.entity.MediaFile;
import com.movie.cms.security.SecurityUtils;
import com.movie.cms.service.MediaService;
import com.movie.cms.service.UploadService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/media")
@CrossOrigin(origins = "*")
public class MediaController {

    @Autowired
    private MediaService mediaService;

    @Autowired
    private UploadService uploadService;

    /**
     * 上传海报
     */
    @PostMapping("/poster")
    public ApiResponse<UploadResult> uploadPoster(
            @RequestParam("file") MultipartFile file,
            @RequestParam Long movieId,
            @RequestParam(defaultValue = "POSTER_VERTICAL") String posterType) throws IOException {
        Long userId = SecurityUtils.getCurrentUserId();
        MediaFile.MediaType type = MediaFile.MediaType.valueOf(posterType);
        UploadResult result = uploadService.uploadImage(file, movieId, type, userId);
        return ApiResponse.success(result);
    }

    /**
     * 获取海报列表
     */
    @GetMapping("/{movieId}/posters")
    public ApiResponse<List<MediaFile>> getPosters(@PathVariable Long movieId) {
        List<MediaFile> posters = mediaService.getPosters(movieId);
        return ApiResponse.success(posters);
    }

    /**
     * 获取剧照列表
     */
    @GetMapping("/{movieId}/stills")
    public ApiResponse<List<MediaFile>> getStills(@PathVariable Long movieId) {
        List<MediaFile> stills = mediaService.getStills(movieId);
        return ApiResponse.success(stills);
    }

    /**
     * 获取预告片列表
     */
    @GetMapping("/{movieId}/trailers")
    public ApiResponse<List<MediaFile>> getTrailers(@PathVariable Long movieId) {
        List<MediaFile> trailers = mediaService.getTrailers(movieId);
        return ApiResponse.success(trailers);
    }

    /**
     * 获取所有媒体文件
     */
    @GetMapping("/{movieId}/all")
    public ApiResponse<List<MediaFile>> getAllMedia(@PathVariable Long movieId) {
        List<MediaFile> media = mediaService.getAllMedia(movieId);
        return ApiResponse.success(media);
    }

    /**
     * 按分组获取媒体文件
     */
    @GetMapping("/{movieId}/group/{groupName}")
    public ApiResponse<List<MediaFile>> getMediaByGroup(
            @PathVariable Long movieId, @PathVariable String groupName) {
        List<MediaFile> media = mediaService.getMediaByGroup(movieId, groupName);
        return ApiResponse.success(media);
    }

    /**
     * 获取媒体文件详情
     */
    @GetMapping("/detail/{id}")
    public ApiResponse<MediaFile> getMediaDetail(@PathVariable Long id) {
        MediaFile media = mediaService.getMediaDetail(id);
        return ApiResponse.success(media);
    }

    /**
     * 删除媒体文件
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteMedia(@PathVariable Long id) {
        mediaService.deleteMedia(id);
        return ApiResponse.success(null);
    }

    /**
     * 更新排序
     */
    @PutMapping("/sort")
    public ApiResponse<Void> updateSort(@RequestBody Map<String, List<Long>> request) {
        List<Long> ids = request.get("ids");
        mediaService.updateSort(ids);
        return ApiResponse.success(null);
    }

    /**
     * 更新分组
     */
    @PutMapping("/{id}/group")
    public ApiResponse<Void> updateGroup(@PathVariable Long id, @RequestBody Map<String, String> request) {
        String groupName = request.get("groupName");
        mediaService.updateGroup(id, groupName);
        return ApiResponse.success(null);
    }
}
