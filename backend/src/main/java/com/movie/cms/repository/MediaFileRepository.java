package com.movie.cms.repository;

import com.movie.cms.entity.MediaFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MediaFileRepository extends JpaRepository<MediaFile, Long> {
    List<MediaFile> findByMovieIdAndMediaTypeOrderBySortOrder(Long movieId, MediaFile.MediaType mediaType);
    List<MediaFile> findByMovieIdOrderBySortOrder(Long movieId);
    List<MediaFile> findByMovieIdAndGroupNameOrderBySortOrder(Long movieId, String groupName);
    void deleteByMovieId(Long movieId);
}
