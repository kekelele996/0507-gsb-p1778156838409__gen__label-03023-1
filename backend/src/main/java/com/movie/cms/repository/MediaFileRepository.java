package com.movie.cms.repository;

import com.movie.cms.entity.MediaFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Map;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {
    List<MediaFile> findByMovieIdAndMediaTypeOrderBySortOrder(Long movieId, MediaFile.MediaType mediaType);
    List<MediaFile> findByMovieIdOrderBySortOrder(Long movieId);
    List<MediaFile> findByMovieIdAndGroupNameOrderBySortOrder(Long movieId, String groupName);
    void deleteByMovieId(Long movieId);

    @Query("SELECT m.mediaType, COUNT(m), COALESCE(SUM(m.fileSize), 0) FROM MediaFile m GROUP BY m.mediaType")
    List<Object[]> getStatsByMediaType();
}
