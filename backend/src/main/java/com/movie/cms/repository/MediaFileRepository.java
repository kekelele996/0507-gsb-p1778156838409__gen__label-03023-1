package com.movie.cms.repository;

import com.movie.cms.entity.MediaFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {
    List<MediaFile> findByMovieIdAndMediaTypeOrderBySortOrder(Long movieId, MediaFile.MediaType mediaType);
    List<MediaFile> findByMovieIdOrderBySortOrder(Long movieId);
    List<MediaFile> findByMovieIdAndGroupNameOrderBySortOrder(Long movieId, String groupName);
    void deleteByMovieId(Long movieId);

    @Query("SELECT COALESCE(SUM(m.fileSize), 0) FROM MediaFile m WHERE m.mediaType = :mediaType")
    Long sumFileSizeByMediaType(@Param("mediaType") MediaFile.MediaType mediaType);

    @Query("SELECT COUNT(m) FROM MediaFile m WHERE m.mediaType = :mediaType")
    Long countByMediaType(@Param("mediaType") MediaFile.MediaType mediaType);
}
