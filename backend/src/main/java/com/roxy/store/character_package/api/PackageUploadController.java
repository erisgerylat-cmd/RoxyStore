package com.roxy.store.character_package.api;

import com.roxy.store.auth.util.JwtTokenUtil;
import com.roxy.store.character_package.dto.UploadResponse;
import com.roxy.store.character_package.service.PackageUploadService;
import com.roxy.store.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/packages/upload")
@RequiredArgsConstructor
@Tag(name = "角色包上传", description = "角色包上传接口")
public class PackageUploadController {

    private final PackageUploadService uploadService;
    private final JwtTokenUtil jwtTokenUtil;

    @PostMapping
    @Operation(summary = "上传角色包", description = "上传 .roxychar 文件")
    public ApiResponse<UploadResponse> uploadPackage(
            @Parameter(description = "角色包文件 (.roxychar)") @RequestParam("file") MultipartFile file,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    ) {
        try {
            Long userId = extractUserId(authorization);
            UploadResponse response = uploadService.uploadPackage(file, userId);
            return ApiResponse.success(response);
        } catch (Exception e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }

    private Long extractUserId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new RuntimeException("缺少有效的 Authorization Token");
        }
        return jwtTokenUtil.getUserIdFromToken(authorization.substring(7));
    }
}
