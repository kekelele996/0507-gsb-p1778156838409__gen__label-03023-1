package com.movie.cms.repository;

import com.movie.cms.entity.MovieContent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface MovieContentRepository extends JpaRepository<MovieContent, Long> {
    Optional<MovieContent> findByMovieId(Long movieId);
    boolean existsByMovieId(Long movieId);
    
    @Query("SELECT MAX(m.movieId) FROM MovieContent m")
    Long findMaxMovieId();
    
    List<MovieContent> findByReviewStatus(MovieContent.ReviewStatus status);
}
