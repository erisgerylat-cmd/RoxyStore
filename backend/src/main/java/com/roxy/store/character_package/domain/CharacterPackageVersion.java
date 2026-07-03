package com.roxy.store.character_package.domain;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "character_package_versions")
@Data
public class CharacterPackageVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "package_id")
    private Long packageId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "package_id", insertable = false, updatable = false)
    private CharacterPackage characterPackage;

    @Column(nullable = false, length = 50)
    private String version;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, name = "manifest_json", columnDefinition = "json")
    private String manifestJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, name = "character_json", columnDefinition = "json")
    private String characterJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VersionStatus status = VersionStatus.UPLOADED;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false, unique = true, name = "file_sha256", length = 64, columnDefinition = "char(64)")
    private String fileSha256;

    @Column(nullable = false, name = "file_size")
    private Long fileSize;

    @Column(nullable = false, name = "object_key", length = 500)
    private String objectKey;

    @Column(name = "download_count", nullable = false)
    private Integer downloadCount = 0;

    @Column(nullable = false, name = "schema_version", length = 20)
    private String schemaVersion;

    @Column(name = "engines_roxycode", length = 50)
    private String enginesRoxycode;

    @Column(name = "published_at")
    private Instant publishedAt;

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

    public enum VersionStatus {
        UPLOADED,
        PARSING,
        PARSE_FAILED,
        SCANNING,
        SCAN_FAILED,
        PENDING_REVIEW,
        REVIEW_REJECTED,
        APPROVED,
        PUBLISHED,
        OFFLINE
    }
}
