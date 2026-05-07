package com.movie.cms.dto;

import lombok.Data;
import java.util.List;

@Data
public class ContentDiffResult {
    private Integer fromVersion;
    private Integer toVersion;
    private List<DiffLine> diffLines;

    @Data
    public static class DiffLine {
        private String type;  // ADD, DELETE, EQUAL
        private String content;
        private Integer lineNumber;
    }
}
