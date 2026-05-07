package com.movie.cms.repository;

import com.movie.cms.entity.StorageQuota;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface StorageQuotaRepository extends JpaRepository<StorageQuota, Long> {
    Optional<StorageQuota> findByUserId(Long userId);
    
    @Query("SELECT SUM(s.usedSpace) FROM StorageQuota s")
    Long getTotalUsedSpace();
}
