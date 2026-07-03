package com.roxy.store.character_package.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roxy.store.character_package.domain.CharacterPackageVersion;
import com.roxy.store.character_package.domain.SecurityScanReport;
import com.roxy.store.character_package.dto.DownloadResponse;
import com.roxy.store.character_package.repository.CharacterPackageVersionRepository;
import com.roxy.store.character_package.repository.SecurityScanReportRepository;
import com.roxy.store.storage.MinioStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 角色包下载服务
 * 为 CLI 提供预签名下载 URL 和安全摘要
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PackageDownloadService {

    private final CharacterPackageVersionRepository versionRepository;
    private final SecurityScanReportRepository scanReportRepository;
    private final MinioStorageService storageService;
    private final ObjectMapper objectMapper;

    /**
     * 生成下载响应（CLI 集成）
     */
    @Transactional
    public DownloadResponse generateDownloadResponse(Long versionId) {
        CharacterPackageVersion version = versionRepository.findById(versionId)
                .orElseThrow(() -> new RuntimeException("版本不存在"));

        // 检查版本状态（只有已发布的版本可以下载）
        if (version.getStatus() != CharacterPackageVersion.VersionStatus.PUBLISHED) {
            throw new RuntimeException("该版本尚未发布");
        }

        // 生成预签名下载 URL（5 分钟有效期）
        String downloadUrl = storageService.generatePresignedDownloadUrl(version.getObjectKey());

        // 计算过期时间
        Instant expiresAt = Instant.now().plusSeconds(5 * 60);
        String expiresAtStr = DateTimeFormatter.ISO_INSTANT.format(expiresAt.atOffset(ZoneOffset.UTC));

        // 获取安全扫描报告
        SecurityScanReport scanReport = scanReportRepository.findByVersionId(versionId)
                .orElse(null);

        // 解析 manifest
        Object manifest = parseManifest(version.getManifestJson());

        // 构建风险摘要
        DownloadResponse.RiskSummary riskSummary = buildRiskSummary(scanReport);

        // 增加下载计数
        version.setDownloadCount(version.getDownloadCount() + 1);
        versionRepository.save(version);

        log.info("生成下载链接: versionId={}, objectKey={}", versionId, version.getObjectKey());

        return DownloadResponse.builder()
                .downloadUrl(downloadUrl)
                .expiresAt(expiresAtStr)
                .sha256(version.getFileSha256())
                .size(version.getFileSize())
                .manifest(manifest)
                .risk(riskSummary)
                .build();
    }

    private Object parseManifest(String manifestJson) {
        try {
            return objectMapper.readValue(manifestJson, Object.class);
        } catch (Exception e) {
            log.error("解析 manifest 失败", e);
            return null;
        }
    }

    private DownloadResponse.RiskSummary buildRiskSummary(SecurityScanReport report) {
        if (report == null) {
            return DownloadResponse.RiskSummary.builder()
                    .level("UNKNOWN")
                    .badges(new ArrayList<>())
                    .hasHooks(false)
                    .hasWorkflows(false)
                    .hasPrompts(false)
                    .hasTools(false)
                    .warnings(new ArrayList<>())
                    .build();
        }

        List<String> warnings = new ArrayList<>();
        if (report.getHasHooks()) {
            warnings.add("包含 hooks 扩展，可能执行敏感操作");
        }
        if (report.getHasWorkflows()) {
            warnings.add("包含 workflows 扩展");
        }
        if (report.getHasTools()) {
            warnings.add("包含自定义工具");
        }

        return DownloadResponse.RiskSummary.builder()
                .level(report.getRiskLevel().name())
                .badges(report.getBadges() != null ? report.getBadges() : new ArrayList<>())
                .hasHooks(report.getHasHooks())
                .hasWorkflows(report.getHasWorkflows())
                .hasPrompts(report.getHasPrompts())
                .hasTools(report.getHasTools())
                .warnings(warnings)
                .build();
    }
}
