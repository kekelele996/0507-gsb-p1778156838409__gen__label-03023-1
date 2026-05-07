package com.movie.cms.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "storage_quota")
public class StorageQuota {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    
    private Long totalQuota = 10737418240L;  // 默认10GB
    private Long usedSpace = 0L;
    
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void preUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    public long getAvailableSpace() {
        return totalQuota - usedSpace;
    }
    
    public double getUsagePercent() {
        return totalQuota > 0 ? (double) usedSpace / totalQuota * 100 : 0;
    }
}
