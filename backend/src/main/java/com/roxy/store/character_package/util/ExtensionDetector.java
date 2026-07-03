package com.roxy.store.character_package.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.roxy.store.character_package.dto.ExtensionSummary;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色包扩展检测器
 * 解析 character.json 中的 extensions 字段，生成扩展摘要
 */
@Slf4j
public class ExtensionDetector {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /**
     * 从 character.json 字符串解析扩展摘要
     */
    public static ExtensionSummary detect(String characterJson) {
        ExtensionSummary.ExtensionSummaryBuilder builder = ExtensionSummary.builder();

        try {
            JsonNode root = MAPPER.readTree(characterJson);
            JsonNode extensions = root.get("extensions");

            if (extensions == null || extensions.isNull()) {
                // 无扩展
                return builder
                        .hasHooks(false)
                        .hasWorkflows(false)
                        .hasPrompts(false)
                        .hasTools(false)
                        .riskLevel(ExtensionSummary.RiskLevel.SAFE)
                        .build();
            }

            // hooks: string (单文件路径)
            boolean hasHooks = false;
            String hooksPath = null;
            JsonNode hooksNode = extensions.get("hooks");
            if (hooksNode != null && !hooksNode.isNull() && hooksNode.isTextual()) {
                hasHooks = !hooksNode.asText().trim().isEmpty();
                hooksPath = hasHooks ? hooksNode.asText().trim() : null;
            }

            // workflows: string[]
            boolean hasWorkflows = false;
            List<String> workflowPaths = new ArrayList<>();
            JsonNode workflowsNode = extensions.get("workflows");
            if (workflowsNode != null && workflowsNode.isArray() && workflowsNode.size() > 0) {
                hasWorkflows = true;
                workflowsNode.forEach(n -> {
                    if (n.isTextual()) workflowPaths.add(n.asText());
                });
            }

            // prompts: object (key -> string)
            boolean hasPrompts = false;
            JsonNode promptsNode = extensions.get("prompts");
            if (promptsNode != null && !promptsNode.isNull() && promptsNode.isObject()) {
                hasPrompts = promptsNode.size() > 0;
            }

            // tools: string[]
            boolean hasTools = false;
            List<String> toolPaths = new ArrayList<>();
            JsonNode toolsNode = extensions.get("tools");
            if (toolsNode != null && toolsNode.isArray() && toolsNode.size() > 0) {
                hasTools = true;
                toolsNode.forEach(n -> {
                    if (n.isTextual()) toolPaths.add(n.asText());
                });
            }

            ExtensionSummary summary = builder
                    .hasHooks(hasHooks)
                    .hasWorkflows(hasWorkflows)
                    .hasPrompts(hasPrompts)
                    .hasTools(hasTools)
                    .hooksPath(hooksPath)
                    .workflowPaths(workflowPaths)
                    .toolPaths(toolPaths)
                    .build();

            summary.setRiskLevel(summary.computeRiskLevel());
            return summary;

        } catch (Exception e) {
            log.error("扩展检测失败", e);
            return builder
                    .hasHooks(false).hasWorkflows(false)
                    .hasPrompts(false).hasTools(false)
                    .riskLevel(ExtensionSummary.RiskLevel.SAFE)
                    .build();
        }
    }

    /**
     * 收集扩展引用的所有文件路径（用于路径安全校验）
     */
    public static List<String> collectExtensionPaths(ExtensionSummary summary) {
        List<String> paths = new ArrayList<>();
        if (summary.getHooksPath() != null) {
            paths.add(summary.getHooksPath());
        }
        if (summary.getWorkflowPaths() != null) {
            paths.addAll(summary.getWorkflowPaths());
        }
        if (summary.getToolPaths() != null) {
            paths.addAll(summary.getToolPaths());
        }
        return paths;
    }
}
