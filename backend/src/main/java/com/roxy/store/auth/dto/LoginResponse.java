package com.roxy.store.auth.dto;

import lombok.Data;

@Data
public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private Long userId;
    private String username;
    private String displayName;
    private String email;
    private String avatarUrl;
}
