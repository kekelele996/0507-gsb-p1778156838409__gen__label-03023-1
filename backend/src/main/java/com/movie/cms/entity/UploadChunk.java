package com.movie.cms.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "upload_chunk")
public class UploadChunk {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileHash;  // 文件MD5

    private Integer chunkIndex;
    private Integer totalChunks;
    private Long chunkSize;
    private String chunkPath;
    private Boolean uploaded = false;

    private LocalDateTime createdAt;
    private LocalDateTime expireAt;

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
        expireAt = LocalDateTime.now().plusDays(1);
    }
}
