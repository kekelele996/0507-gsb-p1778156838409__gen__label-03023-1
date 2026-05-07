package com.movie.cms.repository;

import com.movie.cms.entity.UploadChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UploadChunkRepository extends JpaRepository<UploadChunk, Long> {
    List<UploadChunk> findByFileHash(String fileHash);
    UploadChunk findByFileHashAndChunkIndex(String fileHash, Integer chunkIndex);
    void deleteByFileHash(String fileHash);
    long countByFileHashAndUploadedTrue(String fileHash);
}
