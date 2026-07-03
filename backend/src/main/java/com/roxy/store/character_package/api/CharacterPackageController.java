package com.roxy.store.character_package.api;

import com.roxy.store.character_package.domain.CharacterPackage;
import com.roxy.store.character_package.dto.PackageListItem;
import com.roxy.store.character_package.service.CharacterPackageService;
import com.roxy.store.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/packages")
@RequiredArgsConstructor
@Tag(name = "角色包管理", description = "角色包查询、上传、下载等接口")
public class CharacterPackageController {

    private final CharacterPackageService packageService;

    @GetMapping
    @Operation(summary = "查询角色包列表", description = "分页查询角色包列表，支持关键词搜索和排序")
    public ApiResponse<Page<PackageListItem>> listPackages(
            @Parameter(description = "搜索关键词") @RequestParam(required = false) String q,
            @Parameter(description = "页码，从 0 开始") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页数量") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "排序字段: totalDownloads / ratingAvg / createdAt") @RequestParam(required = false) String sort
    ) {
        Page<PackageListItem> packages;
        if (q != null && !q.isBlank()) {
            packages = packageService.searchPackages(q, page, size, sort);
        } else {
            packages = packageService.listPackages(page, size, sort);
        }
        return ApiResponse.success(packages);
    }

    @GetMapping("/{name}")
    @Operation(summary = "根据包名查询角色包详情")
    public ApiResponse<CharacterPackage> getPackageByName(
            @Parameter(description = "包名") @PathVariable String name
    ) {
        return packageService.findByName(name)
                .map(ApiResponse::success)
                .orElse(ApiResponse.error(404, "角色包不存在"));
    }
}
