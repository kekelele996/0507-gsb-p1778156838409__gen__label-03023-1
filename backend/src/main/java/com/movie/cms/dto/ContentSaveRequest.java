package com.movie.cms.dto;

import com.movie.cms.entity.MovieContent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ContentSaveRequest {
    private Long movieId;
    
    private String title;
    private String plotSummary;
    private String behindScenes;
    private String awards;
    private String fullContent;
    private MovieContent.ContentType contentType;
    private String changeLog;
}
