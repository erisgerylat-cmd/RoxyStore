package com.roxy.store.character_package.service;

import com.roxy.store.character_package.domain.CharacterPackageVersion;
import com.roxy.store.character_package.domain.SecurityScanReport;
import com.roxy.store.character_package.dto.ExtensionSummary;
import com.roxy.store.character_package.repository.CharacterPackageVersionRepository;
import com.roxy.store.character_package.repository.SecurityScanReportRepository;
import com.roxy.store.character_package.util.ExtensionDetector;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * 安全扫描服务
 * 对角色包进行安全扫描，生成安全报告和徽章
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SecurityScanService {

    private final SecurityScanReportRepository scanReportRepository;
    private final CharacterPackageVersionRepository versionRepository;

    /**
     * 扫描角色包版本
     */
    @Transactional
    public SecurityScanReport scanPackageVersion(Long versionId) {
        log.info("开始扫描版本: {}", versionId);

        CharacterPackageVersion version = versionRepository.findById(versionId)
                .orElseThrow(() -> new RuntimeException("版本不存在: " + versionId));

        // 检查是否已扫描
        if (scanReportRepository.existsByVersionId(versionId)) {
            log.warn("版本 {} 已存在扫描报告", versionId);
            return scanReportRepository.findByVersionId(versionId).orElseThrow();
        }

        // 创建扫描报告
        SecurityScanReport report = new SecurityScanReport();
        report.setVersionId(versionId);
        report.setStatus(SecurityScanReport.ScanStatus.SCANNING);
        report.setStartedAt(Instant.now());
        report = scanReportRepository.save(report);

        try {
            // 更新版本状态
            version.setStatus(CharacterPackageVersion.VersionStatus.SCANNING);
            versionRepository.save(version);

            // 执行扫描
            ExtensionSummary extensionSummary = ExtensionDetector.detect(version.getCharacterJson());

            report.setHasHooks(extensionSummary.isHasHooks());
            report.setHasWorkflows(extensionSummary.isHasWorkflows());
            report.setHasPrompts(extensionSummary.isHasPrompts());
            report.setHasTools(extensionSummary.isHasTools());

            // 计算风险等级
            SecurityScanReport.RiskLevel riskLevel = mapRiskLevel(extensionSummary.getRiskLevel());
            report.setRiskLevel(riskLevel);

            // 生成徽章
            List<String> badges = generateBadges(extensionSummary);
            report.setBadges(badges);

            // 计算安全分数
            int score = calculateSecurityScore(extensionSummary);
            report.setScore(score);

            // 生成发现问题列表（此处为简化实现）
            List<SecurityScanReport.Finding> findings = generateFindings(extensionSummary);
            report.setFindings(findings);

            // 完成扫描
            report.setStatus(SecurityScanReport.ScanStatus.COMPLETED);
            report.setFinishedAt(Instant.now());

            // 更新版本状态
            version.setStatus(CharacterPackageVersion.VersionStatus.PENDING_REVIEW);
            versionRepository.save(version);

            log.info("扫描完成: versionId=, risk={}, score={}", versionId, riskLevel, score);

            return scanReportRepository.save(report);

        } catch (Exception e) {
            log.error("扫描失败: versionId={}", versionId, e);
            report.setStatus(SecurityScanReport.ScanStatus.FAILED);
            report.setFinishedAt(Instant.now());
            scanReportRepository.save(report);

            version.setStatus(CharacterPackageVersion.VersionStatus.SCAN_FAILED);
            version.setErrorMessage(e.getMessage());
            versionRepository.save(version);

            throw new RuntimeException("扫描失败: " + e.getMessage(), e);
        }
    }

    private SecurityScanReport.RiskLevel mapRiskLevel(ExtensionSummary.RiskLevel extensionRisk) {
        return SecurityScanReport.RiskLevel.valueOf(extensionRisk.name());
    }

    private List<String> generateBadges(ExtensionSummary summary) {
        List<String> badges = new ArrayList<>();

        if (!summary.isHasHooks() && !summary.isHasWorkflows()
                && !summary.isHasPrompts() && !summary.isHasTools()) {
            badges.add("PURE_CHARACTER");
        }

        if (summary.isHasHooks()) {
            badges.add("HAS_HOOKS");
        }
        if (summary.isHasWorkflows()) {
            badges.add("HAS_WORKFLOWS");
        }
        if (summary.isHasPrompts()) {
            badges.add("HAS_PROMPTS");
        }
        if (summary.isHasTools()) {
            badges.add("HAS_TOOLS");
        }

        return badges;
    }

    private int calculateSecurityScore(ExtensionSummary summary) {
        int score = 100;

        if (summary.isHasPrompts()) score -= 5;
        if (summary.isHasWorkflows()) score -= 15;
        if (summary.isHasTools()) score -= 15;
        if (summary.isHasHooks()) score -= 30;

        return Math.max(0, score);
    }

    private List<SecurityScanReport.Finding> generateFindings(ExtensionSummary summary) {
        List<SecurityScanReport.Finding> findings = new ArrayList<>();

        if (summary.isHasHooks()) {
            SecurityScanReport.Finding finding = new SecurityScanReport.Finding();
            finding.setType("EXTENSION");
            finding.setSeverity("HIGH");
            finding.setMessage("包含 hooks 扩展，可能执行敏感操作");
            finding.setPath(summary.getHooksPath());
            findings.add(finding);
        }

        if (summary.isHasWorkflows()) {
            SecurityScanReport.Finding finding = new SecurityScanReport.Finding();
            finding.setType("EXTENSION");
            finding.setSeverity("MEDIUM");
            finding.setMessage("包含 workflows 扩展");
            findings.add(finding);
        }

        if (summary.isHasTools()) {
            SecurityScanReport.Finding finding = new SecurityScanReport.Finding();
            finding.setType("EXTENSION");
            finding.setSeverity("MEDIUM");
            finding.setMessage("包含自定义工具");
            findings.add(finding);
        }

        return findings;
    }
}
