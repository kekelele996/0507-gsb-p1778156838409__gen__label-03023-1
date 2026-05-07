package com.movie.cms.repository;

import com.movie.cms.entity.ContentVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ContentVersionRepository extends JpaRepository<ContentVersion, Long> {
    List<ContentVersion> findByMovieIdOrderByVersionDesc(Long movieId);
    ContentVersion findByMovieIdAndVersion(Long movieId, Integer version);
    void deleteByMovieId(Long movieId);
}
