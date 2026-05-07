package com.movie.cms.service;

import com.github.difflib.DiffUtils;
import com.github.difflib.patch.AbstractDelta;
import com.github.difflib.patch.Patch;
import com.movie.cms.dto.ContentDiffResult;
import com.movie.cms.dto.ContentSaveRequest;
import com.movie.cms.entity.ContentDraft;
import com.movie.cms.entity.ContentVersion;
import com.movie.cms.entity.MovieContent;
import com.movie.cms.repository.ContentDraftRepository;
import com.movie.cms.repository.ContentVersionRepository;
import com.movie.cms.repository.MediaFileRepository;
import com.movie.cms.repository.MovieContentRepository;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Node;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class ContentService {

    @Autowired
    private MovieContentRepository contentRepository;

    @Autowired
    private ContentVersionRepository versionRepository;

    @Autowired
    private ContentDraftRepository draftRepository;

    @Autowired
    private MediaFileRepository mediaFileRepository;

    private final Parser markdownParser = Parser.builder().build();
    private final HtmlRenderer htmlRenderer = HtmlRenderer.builder().build();

    /**
     * 获取所有电影内容列表
     */
    public List<MovieContent> listAll() {
        return contentRepository.findAll();
    }

    /**
     * 根据用户角色获取电影内容列表
     * - ADMIN/EDITOR: 所有电影
     * - USER: 只有已发布的
     */
    public List<MovieContent> listByRole(boolean isEditorOrAdmin) {
        if (isEditorOrAdmin) {
            return contentRepository.findAll();
        }
        return contentRepository.findByReviewStatus(MovieContent.ReviewStatus.APPROVED);
    }

    /**
     * 保存内容
     */
    @Transactional
    public MovieContent saveContent(ContentSaveRequest request, Long userId) {
        MovieContent content;
        
        if (request.getMovieId() != null) {
            content = contentRepository.findByMovieId(request.getMovieId()).orElse(new MovieContent());
            // 保存历史版本
            if (content.getId() != null) {
                saveVersion(content, request.getChangeLog(), userId);
            }
            content.setMovieId(request.getMovieId());
        } else {
            // 新建电影，自动生成movieId
            content = new MovieContent();
            Long maxMovieId = contentRepository.findMaxMovieId();
            content.setMovieId(maxMovieId != null ? maxMovieId + 1 : 1L);
        }

        if (request.getTitle() != null) {
            content.setTitle(request.getTitle());
        }
        content.setPlotSummary(request.getPlotSummary());
        content.setBehindScenes(request.getBehindScenes());
        content.setAwards(request.getAwards());
        content.setFullContent(request.getFullContent());
        if (request.getContentType() != null) {
            content.setContentType(request.getContentType());
        }
        content.setVersion(content.getVersion() == null ? 1 : content.getVersion() + 1);
        content.setUpdatedBy(userId);

        if (content.getCreatedBy() == null) {
            content.setCreatedBy(userId);
        }

        return contentRepository.save(content);
    }

    /**
     * 保存版本
     */
    private void saveVersion(MovieContent content, String changeLog, Long userId) {
        ContentVersion version = new ContentVersion();
        version.setContentId(content.getId());
        version.setMovieId(content.getMovieId());
        version.setVersion(content.getVersion());
        version.setContent(content.getFullContent());
        version.setChangeLog(changeLog);
        version.setCreatedBy(userId);
        versionRepository.save(version);
    }

    /**
     * 获取内容
     */
    public MovieContent getContent(Long movieId) {
        return contentRepository.findByMovieId(movieId).orElse(null);
    }

    /**
     * 删除电影内容及相关数据
     */
    @Transactional
    public void deleteContent(Long movieId) {
        MovieContent content = contentRepository.findByMovieId(movieId)
                .orElseThrow(() -> new RuntimeException("电影内容不存在"));
        
        // 删除媒体文件记录
        mediaFileRepository.deleteByMovieId(movieId);
        
        // 删除版本历史
        versionRepository.deleteByMovieId(movieId);
        
        // 删除草稿
        draftRepository.deleteByMovieId(movieId);
        
        // 删除电影内容
        contentRepository.delete(content);
    }

    /**
     * 获取历史版本列表
     */
    public List<ContentVersion> getVersionHistory(Long movieId) {
        return versionRepository.findByMovieIdOrderByVersionDesc(movieId);
    }

    /**
     * 获取指定版本内容
     */
    public ContentVersion getVersion(Long movieId, Integer version) {
        return versionRepository.findByMovieIdAndVersion(movieId, version);
    }

    /**
     * 提交审核
     */
    @Transactional
    public MovieContent submitForReview(Long movieId, Long userId) {
        MovieContent content = contentRepository.findByMovieId(movieId)
                .orElseThrow(() -> new RuntimeException("Content not found"));
        content.setReviewStatus(MovieContent.ReviewStatus.PENDING);
        content.setUpdatedBy(userId);
        return contentRepository.save(content);
    }

    /**
     * 审核内容
     */
    @Transactional
    public MovieContent reviewContent(Long movieId, boolean approved, Long userId) {
        MovieContent content = contentRepository.findByMovieId(movieId)
                .orElseThrow(() -> new RuntimeException("Content not found"));
        content.setReviewStatus(approved ? MovieContent.ReviewStatus.APPROVED : MovieContent.ReviewStatus.REJECTED);
        content.setUpdatedBy(userId);
        return contentRepository.save(content);
    }

    /**
     * 保存草稿
     */
    public ContentDraft saveDraft(Long movieId, String content, Long userId) {
        ContentDraft draft = draftRepository.findByMovieIdAndUserId(movieId, userId)
                .orElse(new ContentDraft());
        draft.setMovieId(movieId);
        draft.setUserId(userId);
        draft.setContent(content);
        return draftRepository.save(draft);
    }

    /**
     * 获取草稿
     */
    public ContentDraft getDraft(Long movieId, Long userId) {
        return draftRepository.findByMovieIdAndUserId(movieId, userId).orElse(null);
    }

    /**
     * 内容差异对比
     */
    public ContentDiffResult compareVersions(Long movieId, Integer fromVersion, Integer toVersion) {
        ContentVersion from = versionRepository.findByMovieIdAndVersion(movieId, fromVersion);
        ContentVersion to = versionRepository.findByMovieIdAndVersion(movieId, toVersion);

        if (from == null || to == null) {
            throw new RuntimeException("Version not found");
        }

        List<String> fromLines = Arrays.asList(from.getContent().split("\n"));
        List<String> toLines = Arrays.asList(to.getContent().split("\n"));

        Patch<String> patch = DiffUtils.diff(fromLines, toLines);

        ContentDiffResult result = new ContentDiffResult();
        result.setFromVersion(fromVersion);
        result.setToVersion(toVersion);

        List<ContentDiffResult.DiffLine> diffLines = new ArrayList<>();
        int lineNumber = 0;

        for (AbstractDelta<String> delta : patch.getDeltas()) {
            for (String line : delta.getSource().getLines()) {
                ContentDiffResult.DiffLine diffLine = new ContentDiffResult.DiffLine();
                diffLine.setType("DELETE");
                diffLine.setContent(line);
                diffLine.setLineNumber(++lineNumber);
                diffLines.add(diffLine);
            }
            for (String line : delta.getTarget().getLines()) {
                ContentDiffResult.DiffLine diffLine = new ContentDiffResult.DiffLine();
                diffLine.setType("ADD");
                diffLine.setContent(line);
                diffLine.setLineNumber(++lineNumber);
                diffLines.add(diffLine);
            }
        }

        result.setDiffLines(diffLines);
        return result;
    }

    /**
     * Markdown转HTML
     */
    public String markdownToHtml(String markdown) {
        Node document = markdownParser.parse(markdown);
        return htmlRenderer.render(document);
    }
}
