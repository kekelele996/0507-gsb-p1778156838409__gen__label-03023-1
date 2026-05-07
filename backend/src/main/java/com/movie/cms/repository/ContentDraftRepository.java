package com.movie.cms.repository;

import com.movie.cms.entity.ContentDraft;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ContentDraftRepository extends JpaRepository<ContentDraft, Long> {
    Optional<ContentDraft> findByMovieIdAndUserId(Long movieId, Long userId);
    void deleteByMovieId(Long movieId);
}
