package com.movie.cms.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "movie_content")
public class MovieContent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long movieId;

    private String title;  // 电影名称

    @Column(columnDefinition = "TEXT")
    private String plotSummary;  // 剧情介绍

    @Column(columnDefinition = "TEXT")
    private String behindScenes;  // 幕后故事

    @Column(columnDefinition = "TEXT")
    private String awards;  // 获奖记录

    @Column(columnDefinition = "LONGTEXT")
    private String fullContent;  // 完整富文本内容

    @Enumerated(EnumType.STRING)
    private ContentType contentType = ContentType.RICH_TEXT;

    @Enumerated(EnumType.STRING)
    private ReviewStatus reviewStatus = ReviewStatus.DRAFT;

    private Integer version = 1;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;

    public enum ContentType {
        MARKDOWN, RICH_TEXT
    }

    public enum ReviewStatus {
        DRAFT, PENDING, APPROVED, REJECTED
    }

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
