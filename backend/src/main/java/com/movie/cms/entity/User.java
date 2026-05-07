package com.movie.cms.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "sys_user")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    private String nickname;

    @Enumerated(EnumType.STRING)
    private Role role = Role.USER;

    private Boolean enabled = true;

    private LocalDateTime createdAt;
    private LocalDateTime lastLoginAt;

    public enum Role {
        ADMIN, EDITOR, USER
    }

    @PrePersist
    public void prePersist() {
        createdAt = LocalDateTime.now();
    }
}
