package com.roxy.store.character_package.dto;

import lombok.Data;

@Data
public class UploadResponse {
    private Long versionId;
    private String status;
    private String message;
    private String packageName;
    private String version;
}
