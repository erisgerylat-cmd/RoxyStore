package com.roxy.store.character_package.dto;

import lombok.Data;

@Data
public class UploadResponse {

    private Long versionId;
    private String status;
    private String message;
    private String packageName;
    private String version;

    /** 风险等级: SAFE / LOW / MEDIUM / HIGH / CRITICAL */
    private String riskLevel;

    /** 是否包含 hooks */
    private boolean hasHooks;

    /** 是否包含 workflows */
    private boolean hasWorkflows;

    /** 是否包含 prompts */
    private boolean hasPrompts;

    /** 是否包含 tools */
    private boolean hasTools;
}
