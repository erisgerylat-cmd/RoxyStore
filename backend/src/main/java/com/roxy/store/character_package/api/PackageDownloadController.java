package com.roxy.store.character_package.api;

import com.roxy.store.character_package.dto.DownloadResponse;
import com.roxy.store.character_package.repository.CharacterPackageRepository;
import com.roxy.store.character_package.repository.CharacterPackageVersionRepository;
import com.roxy.store.character_package.service.PackageDownloadService;
import com.roxy.store.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * CLI 集成下载接口
 */
@RestController
@RequestMapping("/packages")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "CLI 集成", description = "CLI 下载接口")
public class PackageDownloadController {

    private final CharacterPackageRepository packageRepository;
    private final CharacterPackageVersionRepository versionRepository;
    private final PackageDownloadService downloadService;

    @PostMapping("/{name}/versions/{version}/download")
    @Operation(summary = "获取下载链接", description = "生成预签名下载 URL，返回 SHA-256 和风险摘要")
    public ApiResponse<DownloadResponse> getDownloadUrl(
            @Parameter(description = "包名") @PathVariable String name,
            @Parameter(description = "版本号") @PathVariable String version
    ) {
        try {
            // 查找包
            var pkg = packageRepository.findByName(name)
                    .orElseThrow(() -> new RuntimeException("角色包不存在: " + name));

            // 查找版本
            var pkgVersion = versionRepository.findByPackageIdAndVersion(pkg.getId(), version)
                    .orElseThrow(() -> new RuntimeException("版本不存在: " + version));

            // 生成下载响应
            DownloadResponse response = downloadService.generateDownloadResponse(pkgVersion.getId());

            log.info("CLI 下载请求: package={}, version={}, versionId={}", name, version, pkgVersion.getId());

            return ApiResponse.success(response);

        } catch (Exception e) {
            log.error("生成下载链接失败: package={}, version={}", name, version, e);
            return ApiResponse.error(400, e.getMessage());
        }
    }
}
