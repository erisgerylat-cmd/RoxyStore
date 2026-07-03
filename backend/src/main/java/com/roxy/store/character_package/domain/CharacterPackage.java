package com.roxy.store.character_package.domain;

import com.roxy.store.user.domain.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "character_packages")
@Data
public class CharacterPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false, name = "display_name", length = 100)
    private String displayName;

    @Column(length = 500)
    private String description;

    @Column(nullable = false, name = "author_name", length = 100)
    private String authorName;

    @Column(name = "author_email")
    private String authorEmail;

    @Column(name = "author_url", length = 500)
    private String authorUrl;

    @Column(nullable = false, name = "owner_id")
    private Long ownerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", insertable = false, updatable = false)
    @JsonIgnore
    private User owner;

    @Column(name = "latest_version_id")
    private Long latestVersionId;

    @Column(name = "total_downloads", nullable = false)
    private Long totalDownloads = 0L;

    @Column(name = "favorite_count", nullable = false)
    private Integer favoriteCount = 0;

    @Column(name = "rating_avg", precision = 3, scale = 2)
    private BigDecimal ratingAvg = BigDecimal.ZERO;

    @Column(name = "rating_count", nullable = false)
    private Integer ratingCount = 0;

    @Column(name = "is_official", nullable = false)
    private Boolean isOfficial = false;

    @Column(name = "repository_type", length = 20)
    private String repositoryType;

    @Column(name = "repository_url", length = 500)
    private String repositoryUrl;

    @Column(length = 50)
    private String license;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private List<String> keywords;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "json")
    private List<String> categories;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
