package com.roxy.store.character_package.dto;

import lombok.Data;
import java.time.Instant;
import java.util.List;

@Data
public class PackageListItem {
    private Long id;
    private String name;
    private String displayName;
    private String description;
    private String authorName;
    private Long totalDownloads;
    private Integer favoriteCount;
    private String ratingAvg;
    private Integer ratingCount;
    private Boolean isOfficial;
    private List<String> keywords;
    private List<String> categories;
    private Instant createdAt;
    private Instant updatedAt;
}
