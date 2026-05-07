package com.movie.cms.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "content_draft")
public class ContentDraft {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long movieId;

    @Column(nullable = false)
    private Long userId;

    @Column(columnDefinition = "LONGTEXT")
    private String content;

    private LocalDateTime savedAt;

    @PrePersist
    @PreUpdate
    public void preSave() {
        savedAt = LocalDateTime.now();
    }
}
