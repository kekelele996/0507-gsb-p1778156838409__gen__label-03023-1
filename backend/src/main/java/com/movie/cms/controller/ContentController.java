package com.movie.cms.controller;

import com.movie.cms.dto.ApiResponse;
import com.movie.cms.dto.ContentDiffResult;
import com.movie.cms.dto.ContentSaveRequest;
import com.movie.cms.entity.ContentDraft;
import com.movie.cms.entity.ContentVersion;
import com.movie.cms.entity.MovieContent;
import com.movie.cms.security.SecurityUtils;
import com.movie.cms.service.ContentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/content")
@CrossOrigin(origins = "*")
public class ContentController {

    @Autowired
    private ContentService contentService;

    /**
     * 获取电影内容列表（根据用户角色过滤）
     * - ADMIN/EDITOR: 所有电影
     * - USER: 只有已发布的
     */
    @GetMapping("/list")
    public ApiResponse<List<MovieContent>> listContents() {
        boolean isEditorOrAdmin = SecurityUtils.isEditor();
        List<MovieContent> contents = contentService.listByRole(isEditorOrAdmin);
        return ApiResponse.success(contents);
    }

    /**
     * 保存内容
     */
    @PostMapping("/save")
    public ApiResponse<MovieContent> saveContent(@Valid @RequestBody ContentSaveRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        MovieContent content = contentService.saveContent(request, userId);
        return ApiResponse.success(content);
    }

    /**
     * 获取内容
     */
    @GetMapping("/{movieId}")
    public ApiResponse<MovieContent> getContent(@PathVariable Long movieId) {
        MovieContent content = contentService.getContent(movieId);
        return ApiResponse.success(content);
    }

    /**
     * 删除电影内容
     */
    @DeleteMapping("/{movieId}")
    public ApiResponse<Void> deleteContent(@PathVariable Long movieId) {
        contentService.deleteContent(movieId);
        return ApiResponse.success(null);
    }

    /**
     * 获取历史版本列表
     */
    @GetMapping("/history/{movieId}")
    public ApiResponse<List<ContentVersion>> getVersionHistory(@PathVariable Long movieId) {
        List<ContentVersion> versions = contentService.getVersionHistory(movieId);
        return ApiResponse.success(versions);
    }

    /**
     * 获取指定版本内容
     */
    @GetMapping("/version/{movieId}/{version}")
    public ApiResponse<ContentVersion> getVersion(@PathVariable Long movieId, @PathVariable Integer version) {
        ContentVersion contentVersion = contentService.getVersion(movieId, version);
        return ApiResponse.success(contentVersion);
    }

    /**
     * 提交审核
     */
    @PostMapping("/review")
    public ApiResponse<MovieContent> submitForReview(@RequestBody Map<String, Long> request) {
        Long movieId = request.get("movieId");
        Long userId = SecurityUtils.getCurrentUserId();
        MovieContent content = contentService.submitForReview(movieId, userId);
        return ApiResponse.success(content);
    }

    /**
     * 审核内容
     */
    @PostMapping("/review/approve")
    public ApiResponse<MovieContent> approveContent(@RequestBody Map<String, Object> request) {
        Long movieId = ((Number) request.get("movieId")).longValue();
        Boolean approved = (Boolean) request.get("approved");
        Long userId = SecurityUtils.getCurrentUserId();
        MovieContent content = contentService.reviewContent(movieId, approved, userId);
        return ApiResponse.success(content);
    }

    /**
     * 保存草稿
     */
    @PostMapping("/draft")
    public ApiResponse<ContentDraft> saveDraft(@RequestBody Map<String, Object> request) {
        Long movieId = ((Number) request.get("movieId")).longValue();
        String content = (String) request.get("content");
        Long userId = SecurityUtils.getCurrentUserId();
        ContentDraft draft = contentService.saveDraft(movieId, content, userId);
        return ApiResponse.success(draft);
    }

    /**
     * 获取草稿
     */
    @GetMapping("/draft/{movieId}")
    public ApiResponse<ContentDraft> getDraft(@PathVariable Long movieId) {
        Long userId = SecurityUtils.getCurrentUserId();
        ContentDraft draft = contentService.getDraft(movieId, userId);
        return ApiResponse.success(draft);
    }

    /**
     * 版本对比
     */
    @GetMapping("/diff/{movieId}")
    public ApiResponse<ContentDiffResult> compareVersions(
            @PathVariable Long movieId,
            @RequestParam Integer fromVersion,
            @RequestParam Integer toVersion) {
        ContentDiffResult diff = contentService.compareVersions(movieId, fromVersion, toVersion);
        return ApiResponse.success(diff);
    }

    /**
     * Markdown转HTML
     */
    @PostMapping("/markdown/render")
    public ApiResponse<String> renderMarkdown(@RequestBody Map<String, String> request) {
        String markdown = request.get("markdown");
        String html = contentService.markdownToHtml(markdown);
        return ApiResponse.success(html);
    }
}
