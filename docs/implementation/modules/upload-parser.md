# 核心模块: 角色包上传解析

## 模块概述

角色包上传解析是商城的核心模块，负责：
1. 接收用户上传的 .roxychar 文件
2. 安全解压并防止 Zip Slip 攻击
3. 解析 manifest.json 并校验 JSON Schema
4. 提取元数据并入库
5. 上传文件到对象存储
6. 触发安全扫描流程

## 技术方案

### 整体流程

```
用户上传 .roxychar
    ↓
前端校验 (扩展名、大小)
    ↓
后端接收 MultipartFile
    ↓
临时存储 + SHA-256 计算
    ↓
创建 PackageVersion (状态: UPLOADED)
    ↓
安全解压到临时目录
    ↓
文件结构校验 (数量、大小、路径、扩展名)
    ↓
定位并解析 manifest.json
    ↓
JSON Schema 校验
    ↓
提取元数据 (name, version, tags, etc.)
    ↓
版本唯一性校验
    ↓
生成文件清单 (role_package_files)
    ↓
上传到 MinIO private bucket
    ↓
更新状态: PARSING → SCANNING
    ↓
清理临时文件
    ↓
触发安全扫描
```

### 状态机

```
UPLOADED    - 文件已上传，等待解析
PARSING     - 正在解析
PARSE_FAILED - 解析失败 (不可恢复)
SCANNING    - 解析成功，进入扫描
SCAN_FAILED - 扫描失败
PENDING_REVIEW - 扫描通过，等待审核
APPROVED    - 审核通过
PUBLISHED   - 已发布
OFFLINE     - 已下架
```

## 核心代码实现

### 1. 上传控制器

```java
package com.roxy.store.rolepkg.api;

import com.roxy.store.common.response.ApiResponse;
import com.roxy.store.rolepkg.dto.UploadRequest;
import com.roxy.store.rolepkg.dto.UploadResponse;
import com.roxy.store.rolepkg.service.PackageUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/packages")
@RequiredArgsConstructor
@Tag(name = "角色包上传")
public class PackageUploadController {

    private final PackageUploadService uploadService;

    @PostMapping("/upload")
    @Operation(summary = "上传角色包")
    public ApiResponse<UploadResponse> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails user) {
        
        Long userId = Long.parseLong(user.getUsername()); // 简化，实际从 UserDetails 获取
        UploadResponse response = uploadService.upload(file, userId);
        return ApiResponse.success(response);
    }

    @GetMapping("/versions/{versionId}/status")
    @Operation(summary = "查询解析状态")
    public ApiResponse<UploadResponse> getStatus(@PathVariable Long versionId) {
        UploadResponse response = uploadService.getStatus(versionId);
        return ApiResponse.success(response);
    }
}
```

### 2. 上传服务 (核心编排)

```java
package com.roxy.store.rolepkg.service;

import com.roxy.store.common.exception.BusinessException;
import com.roxy.store.common.exception.ErrorCode;
import com.roxy.store.rolepkg.domain.PackageVersion;
import com.roxy.store.rolepkg.domain.PackageVersionStatus;
import com.roxy.store.rolepkg.dto.UploadResponse;
import com.roxy.store.rolepkg.repository.PackageVersionRepository;
import com.roxy.store.scan.service.SecurityScanService;
import com.roxy.store.storage.service.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
@Slf4j
public class PackageUploadService {

    private final PackageParseService parseService;
    private final PackageVersionRepository versionRepository;
    private final StorageService storageService;
    private final SecurityScanService scanService;

    @Value("${upload.max-file-size}")
    private long maxFileSize;

    @Transactional
    public UploadResponse upload(MultipartFile file, Long userId) {
        // 1. 前置校验
        validateUpload(file);

        // 2. 计算 SHA-256
        String sha256 = calculateSha256(file);

        // 3. 检查是否已上传
        if (versionRepository.existsBySha256(sha256)) {
            throw new BusinessException(ErrorCode.PACKAGE_DUPLICATE_UPLOAD);
        }

        // 4. 创建版本记录 (状态: UPLOADED)
        PackageVersion version = new PackageVersion();
        version.setStatus(PackageVersionStatus.UPLOADED);
        version.setFileSha256(sha256);
        version.setFileSize(file.getSize());
        version = versionRepository.save(version);

        // 5. 异步解析 (或同步，取决于性能要求)
        try {
            parseAndScan(file, version, userId);
        } catch (Exception e) {
            log.error("解析失败: versionId={}", version.getId(), e);
            version.setStatus(PackageVersionStatus.PARSE_FAILED);
            version.setErrorMessage(e.getMessage());
            versionRepository.save(version);
            throw new BusinessException(ErrorCode.PACKAGE_PARSE_FAILED, e.getMessage());
        }

        return buildResponse(version);
    }

    private void parseAndScan(MultipartFile file, PackageVersion version, Long userId) throws IOException {
        Path tempDir = null;
        try {
            // 6. 更新状态: PARSING
            version.setStatus(PackageVersionStatus.PARSING);
            versionRepository.save(version);

            // 7. 安全解压到临时目录
            tempDir = Files.createTempDirectory("roxystore-upload-");
            SafeZipExtractor.extract(file.getInputStream(), tempDir);

            // 8. 解析 manifest 并校验
            ParsedPackage parsed = parseService.parse(tempDir);

            // 9. 版本唯一性校验
            validateVersion(parsed, userId);

            // 10. 上传到对象存储
            String objectKey = storageService.uploadPackage(file, parsed);

            // 11. 更新版本信息
            updateVersion(version, parsed, objectKey);

            // 12. 生成文件清单
            parseService.generateFileManifest(tempDir, version);

            // 13. 更新状态: SCANNING
            version.setStatus(PackageVersionStatus.SCANNING);
            versionRepository.save(version);

            // 14. 触发安全扫描
            scanService.scanAsync(version.getId(), tempDir);

        } finally {
            // 15. 清理临时文件
            if (tempDir != null) {
                deleteDirectory(tempDir);
            }
        }
    }

    private void validateUpload(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(ErrorCode.UPLOAD_FILE_EMPTY);
        }

        if (file.getSize() > maxFileSize) {
            throw new BusinessException(ErrorCode.UPLOAD_FILE_TOO_LARGE);
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.endsWith(".roxychar")) {
            throw new BusinessException(ErrorCode.UPLOAD_INVALID_EXTENSION);
        }
    }

    private String calculateSha256(MultipartFile file) {
        try {
            return HashUtils.sha256(file.getInputStream());
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.UPLOAD_HASH_FAILED);
        }
    }

    private void validateVersion(ParsedPackage parsed, Long userId) {
        String slug = parsed.getManifest().getSlug();
        String version = parsed.getManifest().getVersion();

        // 检查 slug 是否已存在
        boolean exists = versionRepository.existsBySlugAndVersion(slug, version);
        if (exists) {
            throw new BusinessException(ErrorCode.PACKAGE_VERSION_EXISTS);
        }

        // 检查 slug 所有权
        versionRepository.findFirstBySlugOrderByCreatedAtDesc(slug)
                .ifPresent(existing -> {
                    if (!existing.getOwnerId().equals(userId)) {
                        throw new BusinessException(ErrorCode.PACKAGE_SLUG_OWNED_BY_OTHER);
                    }
                });
    }

    private void updateVersion(PackageVersion version, ParsedPackage parsed, String objectKey) {
        Manifest manifest = parsed.getManifest();
        version.setSlug(manifest.getSlug());
        version.setName(manifest.getName());
        version.setVersion(manifest.getVersion());
        version.setSummary(manifest.getSummary());
        version.setManifestJson(JsonUtils.toJson(manifest));
        version.setSchemaVersion(manifest.getSchemaVersion());
        version.setObjectKey(objectKey);
        versionRepository.save(version);
    }

    public UploadResponse getStatus(Long versionId) {
        PackageVersion version = versionRepository.findById(versionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PACKAGE_NOT_FOUND));
        return buildResponse(version);
    }

    private UploadResponse buildResponse(PackageVersion version) {
        return UploadResponse.builder()
                .versionId(version.getId())
                .status(version.getStatus())
                .name(version.getName())
                .version(version.getVersion())
                .message(version.getErrorMessage())
                .build();
    }

    private void deleteDirectory(Path dir) {
        try {
            Files.walk(dir)
                    .sorted((a, b) -> -a.compareTo(b))
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException e) {
                            log.warn("无法删除临时文件: {}", path, e);
                        }
                    });
        } catch (IOException e) {
            log.warn("清理临时目录失败: {}", dir, e);
        }
    }
}
```

### 3. Zip Slip 防护

```java
package com.roxy.store.rolepkg.util;

import com.roxy.store.common.exception.BusinessException;
import com.roxy.store.common.exception.ErrorCode;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@UtilityClass
@Slf4j
public class SafeZipExtractor {

    private static final int MAX_FILE_COUNT = 200;
    private static final long MAX_TOTAL_SIZE = 100 * 1024 * 1024; // 100MB
    private static final long MAX_SINGLE_FILE_SIZE = 10 * 1024 * 1024; // 10MB

    public static void extract(InputStream inputStream, Path targetDir) throws IOException {
        int fileCount = 0;
        long totalSize = 0;

        try (ZipInputStream zis = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                fileCount++;
                if (fileCount > MAX_FILE_COUNT) {
                    throw new BusinessException(ErrorCode.ZIP_TOO_MANY_FILES);
                }

                // 安全路径解析
                Path targetPath = safeResolve(targetDir, entry.getName());

                if (entry.isDirectory()) {
                    Files.createDirectories(targetPath);
                } else {
                    // 创建父目录
                    Files.createDirectories(targetPath.getParent());

                    // 写入文件
                    long fileSize = extractFile(zis, targetPath);
                    totalSize += fileSize;

                    if (totalSize > MAX_TOTAL_SIZE) {
                        throw new BusinessException(ErrorCode.ZIP_TOO_LARGE);
                    }

                    log.debug("解压文件: {} ({} bytes)", entry.getName(), fileSize);
                }

                zis.closeEntry();
            }
        }

        log.info("解压完成: {} 个文件, 总大小 {} bytes", fileCount, totalSize);
    }

    /**
     * 安全路径解析 - 防止 Zip Slip 攻击
     */
    private static Path safeResolve(Path targetDir, String entryName) {
        // 1. 拒绝绝对路径
        if (entryName.startsWith("/") || entryName.startsWith("\\")) {
            throw new BusinessException(ErrorCode.ZIP_ABSOLUTE_PATH);
        }

        // 2. 拒绝包含 .. 的路径
        if (entryName.contains("..")) {
            throw new BusinessException(ErrorCode.ZIP_PATH_TRAVERSAL);
        }

        // 3. 规范化路径
        Path resolved = targetDir.resolve(entryName).normalize();

        // 4. 验证解析后的路径仍在目标目录内
        if (!resolved.startsWith(targetDir)) {
            log.error("检测到路径穿越攻击: entry={}, resolved={}, target={}", 
                    entryName, resolved, targetDir);
            throw new BusinessException(ErrorCode.ZIP_SLIP_DETECTED);
        }

        return resolved;
    }

    private static long extractFile(ZipInputStream zis, Path targetPath) throws IOException {
        long size = 0;
        try (OutputStream os = Files.newOutputStream(targetPath)) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = zis.read(buffer)) > 0) {
                size += len;
                if (size > MAX_SINGLE_FILE_SIZE) {
                    throw new BusinessException(ErrorCode.ZIP_FILE_TOO_LARGE);
                }
                os.write(buffer, 0, len);
            }
        }
        return size;
    }
}
```

### 4. Manifest 解析服务

```java
package com.roxy.store.rolepkg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import com.roxy.store.common.exception.BusinessException;
import com.roxy.store.common.exception.ErrorCode;
import com.roxy.store.rolepkg.domain.Manifest;
import com.roxy.store.rolepkg.domain.PackageFile;
import com.roxy.store.rolepkg.domain.PackageVersion;
import com.roxy.store.rolepkg.domain.ParsedPackage;
import com.roxy.store.rolepkg.repository.PackageFileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Slf4j
public class PackageParseService {

    private final ObjectMapper objectMapper;
    private final PackageFileRepository fileRepository;

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".json", ".md", ".txt", ".png", ".jpg", ".jpeg", ".webp",
            ".yaml", ".yml", ".toml"
    );

    public ParsedPackage parse(Path packageDir) throws IOException {
        // 1. 验证文件结构
        validateFileStructure(packageDir);

        // 2. 定位 manifest.json
        Path manifestPath = packageDir.resolve("manifest.json");
        if (!Files.exists(manifestPath)) {
            throw new BusinessException(ErrorCode.MANIFEST_NOT_FOUND);
        }

        // 3. 读取并解析 manifest
        String manifestJson = Files.readString(manifestPath);
        
        // 4. JSON Schema 校验
        validateManifestSchema(manifestJson);

        // 5. 反序列化为对象
        Manifest manifest = objectMapper.readValue(manifestJson, Manifest.class);

        // 6. 读取 README (可选)
        String readme = null;
        Path readmePath = packageDir.resolve("README.md");
        if (Files.exists(readmePath)) {
            readme = Files.readString(readmePath);
        }

        return new ParsedPackage(manifest, readme);
    }

    private void validateFileStructure(Path dir) throws IOException {
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.forEach(path -> {
                if (Files.isRegularFile(path)) {
                    String filename = path.getFileName().toString();
                    
                    // 检查扩展名
                    boolean allowed = ALLOWED_EXTENSIONS.stream()
                            .anyMatch(filename::endsWith);
                    
                    if (!allowed) {
                        log.error("不允许的文件类型: {}", filename);
                        throw new BusinessException(ErrorCode.INVALID_FILE_TYPE, filename);
                    }

                    // 检查是否为可执行文件
                    if (Files.isExecutable(path)) {
                        throw new BusinessException(ErrorCode.EXECUTABLE_FILE_DETECTED, filename);
                    }
                }
            });
        }
    }

    private void validateManifestSchema(String manifestJson) {
        try {
            // 加载 JSON Schema
            JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);
            JsonSchema schema = factory.getSchema(
                    new ClassPathResource("schemas/role-manifest.schema.json").getInputStream()
            );

            // 校验
            Set<ValidationMessage> errors = schema.validate(
                    objectMapper.readTree(manifestJson)
            );

            if (!errors.isEmpty()) {
                String errorMsg = errors.stream()
                        .map(ValidationMessage::getMessage)
                        .reduce((a, b) -> a + "; " + b)
                        .orElse("Schema 校验失败");
                
                log.error("Manifest schema 校验失败: {}", errorMsg);
                throw new BusinessException(ErrorCode.MANIFEST_INVALID_SCHEMA, errorMsg);
            }

        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SCHEMA_LOAD_FAILED);
        }
    }

    public void generateFileManifest(Path packageDir, PackageVersion version) throws IOException {
        try (Stream<Path> paths = Files.walk(packageDir)) {
            paths.filter(Files::isRegularFile)
                    .forEach(path -> {
                        try {
                            PackageFile file = new PackageFile();
                            file.setVersionId(version.getId());
                            file.setPath(packageDir.relativize(path).toString());
                            file.setSize(Files.size(path));
                            file.setSha256(HashUtils.sha256(path));
                            file.setFileType(detectFileType(path));
                            file.setExecutable(Files.isExecutable(path));
                            
                            fileRepository.save(file);
                        } catch (IOException e) {
                            log.error("生成文件清单失败: {}", path, e);
                        }
                    });
        }
    }

    private String detectFileType(Path path) {
        String filename = path.getFileName().toString();
        if (filename.endsWith(".json")) return "json";
        if (filename.endsWith(".md")) return "markdown";
        if (filename.matches(".*\\.(png|jpg|jpeg|webp)")) return "image";
        if (filename.matches(".*\\.(yaml|yml)")) return "yaml";
        return "other";
    }
}
```

### 5. 数据模型

```java
package com.roxy.store.rolepkg.domain;

import jakarta.persistence.*;
import lombok.Data;
import java.time.Instant;

@Entity
@Table(name = "role_package_versions")
@Data
public class PackageVersion {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String slug;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String version;

    private String summary;

    @Column(columnDefinition = "TEXT")
    private String manifestJson;

    private String schemaVersion;

    private String objectKey;

    @Column(nullable = false, unique = true)
    private String fileSha256;

    private Long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PackageVersionStatus status;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    private Long ownerId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
```

```java
package com.roxy.store.rolepkg.domain;

public enum PackageVersionStatus {
    UPLOADED,
    PARSING,
    PARSE_FAILED,
    SCANNING,
    SCAN_FAILED,
    PENDING_REVIEW,
    REVIEW_REJECTED,
    APPROVED,
    PUBLISHED,
    OFFLINE,
    DELETED
}
```

## 前端实现

### 上传组件

```vue
<template>
  <div class="upload-container">
    <el-upload
      ref="uploadRef"
      :action="uploadUrl"
      :headers="uploadHeaders"
      :before-upload="beforeUpload"
      :on-success="handleSuccess"
      :on-error="handleError"
      :on-progress="handleProgress"
      :show-file-list="true"
      :limit="1"
      accept=".roxychar"
      drag
    >
      <el-icon class="el-icon--upload"><upload-filled /></el-icon>
      <div class="el-upload__text">
        将 .roxychar 文件拖到此处，或<em>点击上传</em>
      </div>
      <template #tip>
        <div class="el-upload__tip">
          仅支持 .roxychar 格式，文件大小不超过 20MB
        </div>
      </template>
    </el-upload>

    <el-progress
      v-if="uploading"
      :percentage="uploadProgress"
      :status="uploadStatus"
    />

    <el-alert
      v-if="uploadResult"
      :title="uploadResult.message"
      :type="uploadResult.type"
      :closable="false"
      show-icon
      style="margin-top: 20px"
    />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import type { UploadProgressEvent } from 'element-plus'

const uploadUrl = '/api/packages/upload'
const uploadHeaders = ref({
  Authorization: `Bearer ${localStorage.getItem('token')}`,
})

const uploading = ref(false)
const uploadProgress = ref(0)
const uploadStatus = ref<'success' | 'exception' | 'warning'>()
const uploadResult = ref<{ type: string; message: string } | null>(null)

const beforeUpload = (file: File) => {
  const isRoxyChar = file.name.endsWith('.roxychar')
  const isLt20M = file.size / 1024 / 1024 < 20

  if (!isRoxyChar) {
    ElMessage.error('只能上传 .roxychar 格式的文件!')
    return false
  }
  if (!isLt20M) {
    ElMessage.error('文件大小不能超过 20MB!')
    return false
  }

  uploading.value = true
  uploadProgress.value = 0
  uploadResult.value = null
  return true
}

const handleProgress = (event: UploadProgressEvent) => {
  uploadProgress.value = Math.floor(event.percent)
}

const handleSuccess = (response: any) => {
  uploading.value = false
  uploadStatus.value = 'success'
  uploadResult.value = {
    type: 'success',
    message: `上传成功! 版本ID: ${response.versionId}`,
  }
  ElMessage.success('角色包上传成功，正在解析...')
}

const handleError = (error: any) => {
  uploading.value = false
  uploadStatus.value = 'exception'
  uploadResult.value = {
    type: 'error',
    message: error.message || '上传失败',
  }
  ElMessage.error('上传失败，请重试')
}
</script>

<style scoped>
.upload-container {
  max-width: 600px;
  margin: 0 auto;
  padding: 40px;
}
</style>
```

## 测试策略

### 单元测试

```java
@SpringBootTest
class SafeZipExtractorTest {

    @Test
    void shouldRejectZipSlipAttack() {
        // 构造包含 ../ 的恶意 zip
        Path maliciousZip = createMaliciousZip("../../etc/passwd");
        Path targetDir = Files.createTempDirectory("test");

        assertThrows(BusinessException.class, () -> {
            SafeZipExtractor.extract(Files.newInputStream(maliciousZip), targetDir);
        });
    }

    @Test
    void shouldRejectAbsolutePath() {
        Path maliciousZip = createMaliciousZip("/etc/passwd");
        Path targetDir = Files.createTempDirectory("test");

        assertThrows(BusinessException.class, () -> {
            SafeZipExtractor.extract(Files.newInputStream(maliciousZip), targetDir);
        });
    }

    @Test
    void shouldExtractValidZip() {
        Path validZip = createValidRoxyCharZip();
        Path targetDir = Files.createTempDirectory("test");

        assertDoesNotThrow(() -> {
            SafeZipExtractor.extract(Files.newInputStream(validZip), targetDir);
        });

        assertTrue(Files.exists(targetDir.resolve("manifest.json")));
    }
}
```

### 集成测试

```java
@SpringBootTest
@Testcontainers
class PackageUploadIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0");

    @Autowired
    private PackageUploadService uploadService;

    @Test
    void shouldUploadValidPackage() {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-package.roxychar",
                "application/zip",
                createValidZipBytes()
        );

        UploadResponse response = uploadService.upload(file, 1L);

        assertNotNull(response.getVersionId());
        assertEquals(PackageVersionStatus.SCANNING, response.getStatus());
    }

    @Test
    void shouldRejectDuplicateUpload() {
        // 第一次上传成功
        MockMultipartFile file = createSameZipFile();
        uploadService.upload(file, 1L);

        // 第二次上传应该失败
        assertThrows(BusinessException.class, () -> {
            uploadService.upload(file, 1L);
        });
    }
}
```

## 安全检查清单

- ✅ Zip Slip 防护: 路径规范化 + 前缀检查
- ✅ 文件大小限制: 单文件 10MB, 总计 100MB, 包体 20MB
- ✅ 文件数量限制: 最多 200 个文件
- ✅ 扩展名白名单: 仅允许安全文件类型
- ✅ 可执行文件检测: 拒绝可执行权限文件
- ✅ 绝对路径拒绝: 不允许 / 或 \ 开头
- ✅ 路径穿越拒绝: 不允许包含 ..
- ✅ SHA-256 完整性: 检测重复上传
- ✅ 临时文件清理: finally 块确保清理

## 性能优化

1. **异步处理**: 解析和扫描可以异步化，避免阻塞用户请求
2. **流式处理**: 大文件使用流式读取，避免内存溢出
3. **并发限制**: 使用线程池控制并发解析数量
4. **缓存 Schema**: JSON Schema 加载后缓存复用

## 下一步

完成上传解析后，进入 [安全扫描模块](./security-scanner.md)
