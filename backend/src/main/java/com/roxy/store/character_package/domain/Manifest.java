package com.roxy.store.character_package.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class Manifest {

    @JsonProperty("schemaVersion")
    private String schemaVersion;

    private String name;

    private String version;

    @JsonProperty("displayName")
    private String displayName;

    private String description;

    private Author author;

    private String license;

    private Repository repository;

    private List<String> keywords;

    private List<String> categories;

    @JsonProperty("ageRating")
    private String ageRating;

    private String main;

    private Contributes contributes;

    private Map<String, String> engines;

    private Map<String, String> dependencies;

    @Data
    public static class Author {
        private String name;
        private String email;
        private String url;
    }

    @Data
    public static class Repository {
        private String type;
        private String url;
    }

    @Data
    public static class Contributes {
        private String character;
        private List<String> themes;
    }
}
