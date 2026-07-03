package com.roxy.store.character_package.dto;

import lombok.Data;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

/**
 * 角色包扩展摘要
 * 记录角色包包含的 hooks / workflows / prompts / tools 信息及对应风险等级
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ExtensionSummary {

    /** 是否包含 hooks */
    private boolean hasHooks;

    /** 是否包含 workflows */
    private boolean hasWorkflows;

    /** 是否包含 prompts */
    private boolean hasPrompts;

    /** 是否包含 tools */
    private boolean hasTools;

    /** 风险等级 */
    private RiskLevel riskLevel;

    /** hooks 文件路径 */
    private String hooksPath;

    /** workflows 文件路径列表 */
    private java.util.List<String> workflowPaths;

    /** tools 文件路径列表 */
    private java.util.List<String> toolPaths;

    public enum RiskLevel {
        /** 纯角色，无任何扩展 */
        SAFE,
        /** 有 prompts */
        LOW,
        /** 有 workflows */
        MEDIUM,
        /** 有 hooks */
        HIGH,
        /** 有危险 hooks 或工具 */
        CRITICAL
    }

    /**
     * 根据扩展信息计算风险等级
     */
    public RiskLevel computeRiskLevel() {
        if (hasHooks) return RiskLevel.HIGH;
        if (hasWorkflows) return RiskLevel.MEDIUM;
        if (hasTools) return RiskLevel.MEDIUM;
        if (hasPrompts) return RiskLevel.LOW;
        return RiskLevel.SAFE;
    }
}
