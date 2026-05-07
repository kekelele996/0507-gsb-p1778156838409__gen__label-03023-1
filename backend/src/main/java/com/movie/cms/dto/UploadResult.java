package com.movie.cms.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UploadResult {
    private Long fileId;
    private String url;
    private String thumbnailUrl;
    private String originalName;
    private Long fileSize;
    private Integer width;
    private Integer height;
}
