package com.movie.cms.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "media_file")
public class MediaFile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long movieId;

    @Enumerated(EnumType.STRING)
    private MediaType mediaType;

    private String originalName;
    private String storagePath;
    private String url;
    private String thumbnailUrl;
    private Long fileSize;
    private String mimeType;
    private Integer width;
    private Integer height;
    private Long duration;  // 视频时长(秒)

    private String groupName;  // 分组名称
    private Integer sortOrder = 0;

    @Enumerated(EnumType.STRING)
    private ProcessStatus processStatus = ProcessStatus.PENDING;

    private LocalDateTime createdAt;
    private Long createdBy;

    public enum MediaType {
        POSTER_VERTICAL,    // 竖版海报
        POSTER_HORIZONTAL,  // 横版海报
        STILL,              // 剧照
        TRAILER,            // 预告片
        OTHER
    }

    public enum ProcessStatus {
        PENDING, PROCESSING, COMPLETED, FAILED
    }

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
