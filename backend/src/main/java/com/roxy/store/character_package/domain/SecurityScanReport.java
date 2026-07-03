package com.roxy.store.character_package.domain;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

@Entity
@Table(name = "security_scan_reports")
@Data
public class SecurityScanReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, name = "version_id")
    private Long versionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ScanStatus status = ScanStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "risk_level")
    private RiskLevel riskLevel = RiskLevel.SAFE;

    @Column(nullable = false)
    private Integer score = 100;

    @Column(nullable = false, name = "has_hooks")
    private Boolean hasHooks = false;

    @Column(nullable = false, name = "has_workflows")
    private Boolean hasWorkflows = false;

    @Column(nullable = false, name = "has_prompts")
    private Boolean hasPrompts = false;

    @Column(nullable = false, name = "has_tools")
    private Boolean hasTools = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "badges_json", columnDefinition = "json")
    private List<String> badges;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "findings_json", columnDefinition = "json")
    private List<Finding> findings;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }

    public enum ScanStatus {
        PENDING,
        SCANNING,
        COMPLETED,
        FAILED
    }

    public enum RiskLevel {
        SAFE,
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    @Data
    public static class Finding {
        private String type;
        private String severity;
        private String message;
        private String path;
    }
}
