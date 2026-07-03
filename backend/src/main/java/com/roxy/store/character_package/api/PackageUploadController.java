package com.roxy.store.character_package.api;

import com.roxy.store.character_package.dto.UploadResponse;
import com.roxy.store.character_package.service.PackageUploadService;
import com.roxy.store.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/packages/upload")
@RequiredArgsConstructor
@Tag(name = "角色包上传", description = "角色包上传接口")
public class PackageUploadController {

    private final PackageUploadService uploadService;

    @PostMapping
    @Operation(summary = "上传角色包", description = "上传 .roxychar 文件")
    public ApiResponse<UploadResponse> uploadPackage(
            @Parameter(description = "角色包文件 (.roxychar)") @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        try {
            // 从认证信息中获取用户 ID (简化处理，实际应从 JWT 中获取)
            Long userId = 1L; // 临时写死，后续从 authentication 中获取

            UploadResponse response = uploadService.uploadPackage(file, userId);
            return ApiResponse.success(response);
        } catch (Exception e) {
            return ApiResponse.error(400, e.getMessage());
        }
    }
}
