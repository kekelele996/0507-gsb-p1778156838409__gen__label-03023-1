package com.movie.cms.dto;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class ChunkUploadRequest {
    private String fileHash;
    private String fileName;
    private Integer chunkIndex;
    private Integer totalChunks;
    private Long totalSize;
    private MultipartFile chunk;
}
