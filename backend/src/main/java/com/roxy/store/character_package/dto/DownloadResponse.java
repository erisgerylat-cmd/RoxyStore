package com.roxy.store.character_package.dto;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * CLI 下载响应
 * 包含预签名下载 URL、SHA-256 校验值、风险摘要
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DownloadResponse {

    /** 预签名下载 URL（5 分钟有效期） */
    private String downloadUrl;

    /** URL 过期时间 (ISO-8601) */
    private String expiresAt;

    /** 文件 SHA-256 哈希（CLI 必须校验）*/
    private String sha256;

    /** 文件大小（字节） */
    private Long size;

    /** manifest 快照（CLI 可提前检查兼容性） */
    private Object manifest;

    /** 风险摘要 */
    private RiskSummary risk;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class RiskSummary {
        /** 风险等级: SAFE / LOW / MEDIUM / HIGH / CRITICAL */
        private String level;

        /** 安全徽章列表 */
        private List<String> badges;

        /** 是否包含 hooks */
        private boolean hasHooks;

        /** 是否包含 workflows */
        private boolean hasWorkflows;

        /** 是否包含 prompts */
        private boolean hasPrompts;

        /** 是否包含 tools */
        private boolean hasTools;

        /** 安全警告列表 */
        private List<String> warnings;
    }
}
