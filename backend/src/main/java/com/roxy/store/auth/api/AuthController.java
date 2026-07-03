package com.roxy.store.auth.api;

import com.roxy.store.auth.dto.LoginRequest;
import com.roxy.store.auth.dto.LoginResponse;
import com.roxy.store.auth.dto.RegisterRequest;
import com.roxy.store.auth.service.AuthService;
import com.roxy.store.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "认证", description = "用户注册、登录、刷新 Token")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "用户注册")
    public ApiResponse<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        try {
            LoginResponse response = authService.register(request);
            return ApiResponse.success(response);
        } catch (Exception e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    @PostMapping("/login")
    @Operation(summary = "用户登录")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            LoginResponse response = authService.login(request);
            return ApiResponse.success(response);
        } catch (Exception e) {
            return ApiResponse.error(401, "用户名或密码错误");
        }
    }

    @PostMapping("/refresh")
    @Operation(summary = "刷新 Access Token")
    public ApiResponse<LoginResponse> refresh(@RequestHeader("Refresh-Token") String refreshToken) {
        try {
            LoginResponse response = authService.refreshToken(refreshToken);
            return ApiResponse.success(response);
        } catch (Exception e) {
            return ApiResponse.error(401, "Refresh Token 无效或已过期");
        }
    }
}
