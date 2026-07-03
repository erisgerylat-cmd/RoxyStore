package com.roxy.store.character_package.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roxy.store.character_package.domain.CharacterPackage;
import com.roxy.store.character_package.domain.CharacterPackageVersion;
import com.roxy.store.character_package.domain.Manifest;
import com.roxy.store.character_package.dto.ExtensionSummary;
import com.roxy.store.character_package.dto.UploadResponse;
import com.roxy.store.character_package.repository.CharacterPackageRepository;
import com.roxy.store.character_package.repository.CharacterPackageVersionRepository;
import com.roxy.store.character_package.util.ExtensionDetector;
import com.roxy.store.character_package.util.PackagePathValidator;
import com.roxy.store.common.validator.JsonSchemaValidator;
import com.roxy.store.storage.MinioStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class PackageUploadService {

    private final CharacterPackageRepository packageRepository;
    private final CharacterPackageVersionRepository versionRepository;
    private final JsonSchemaValidator schemaValidator;
    private final ObjectMapper objectMapper;
    private final MinioStorageService storageService;
    private final SecurityScanService securityScanService;

    @Transactional
    public UploadResponse uploadPackage(MultipartFile file, Long userId) {
        try {
            // 1. 基础验证
            validateFile(file);

            // 2. 计算 SHA-256
            String sha256 = calculateSHA256(file);

            // 检查是否已存在
            if (versionRepository.existsByFileSha256(sha256)) {
                throw new RuntimeException("该文件已存在");
            }

            // 3. 创建临时目录
            Path tempDir = Files.createTempDirectory("roxychar-");
            log.info("临时目录: {}", tempDir);

            try {
                // 4. 安全解压
                extractZip(file, tempDir);

                // 5. 定位包根目录
                Path pkgRoot = locatePackageRoot(tempDir);
                log.info("包根目录: {}", pkgRoot);

                // 6. 读取并校验 manifest.json
                String manifestContent = readFile(pkgRoot.resolve("manifest.json"));
                schemaValidator.validate(manifestContent, "schemas/character-package-manifest.schema.json");

                Manifest manifest = objectMapper.readValue(manifestContent, Manifest.class);

                // 7. 定位 character.json 入口
                String characterPath = resolveCharacterEntry(manifest);
                Path characterFile = PackagePathValidator.resolvePackagePath(pkgRoot, characterPath);
                String characterContent = readFile(characterFile);
                schemaValidator.validate(characterContent, "schemas/character.schema.json");

                // 8. 扩展检测
                ExtensionSummary extensionSummary = ExtensionDetector.detect(characterContent);
                log.info("扩展摘要: hooks={}, workflows={}, prompts={}, tools={}, risk={}",
                        extensionSummary.isHasHooks(), extensionSummary.isHasWorkflows(),
                        extensionSummary.isHasPrompts(), extensionSummary.isHasTools(),
                        extensionSummary.getRiskLevel());

                // 9. 校验扩展引用路径安全
                List<String> extensionPaths = ExtensionDetector.collectExtensionPaths(extensionSummary);
                PackagePathValidator.validatePaths(extensionPaths);

                // 10. 创建或获取 CharacterPackage
                CharacterPackage pkg = packageRepository.findByName(manifest.getName())
                        .orElseGet(() -> createPackage(manifest, userId));

                // 11. 检查版本是否已存在
                if (versionRepository.existsByPackageIdAndVersion(pkg.getId(), manifest.getVersion())) {
                    throw new RuntimeException("版本 " + manifest.getVersion() + " 已存在");
                }

                // 12. 创建 CharacterPackageVersion
                CharacterPackageVersion version = new CharacterPackageVersion();
                version.setPackageId(pkg.getId());
                version.setVersion(manifest.getVersion());
                version.setManifestJson(manifestContent);
                version.setCharacterJson(characterContent);
                version.setStatus(CharacterPackageVersion.VersionStatus.UPLOADED);
                version.setFileSha256(sha256);
                version.setFileSize(file.getSize());
                version.setObjectKey("packages/" + manifest.getName() + "/" + manifest.getVersion() + ".roxychar");
                version.setSchemaVersion(manifest.getSchemaVersion());

                if (manifest.getEngines() != null) {
                    version.setEnginesRoxycode(manifest.getEngines().get("roxycode"));
                }

                version = versionRepository.save(version);

                // 13. 上传文件到 MinIO private bucket
                String objectKey = version.getObjectKey();
                log.info("上传文件到 MinIO: {}", objectKey);
                storageService.uploadFile(objectKey, file);

                // 14. 触发安全扫描（异步）
                log.info("触发安全扫描: versionId={}", version.getId());
                try {
                    securityScanService.scanPackageVersion(version.getId());
                } catch (Exception e) {
                    log.error("安全扫描触发失败: versionId={}", version.getId(), e);
                    // 扫描失败不阻断上传流程
                }

                // 15. 构建响应
                UploadResponse response = new UploadResponse();
                response.setVersionId(version.getId());
                response.setStatus("UPLOADED");
                response.setMessage("上传成功，等待扫描");
                response.setPackageName(manifest.getName());
                response.setVersion(manifest.getVersion());
                response.setRiskLevel(extensionSummary.getRiskLevel().name());
                response.setHasHooks(extensionSummary.isHasHooks());
                response.setHasWorkflows(extensionSummary.isHasWorkflows());
                response.setHasPrompts(extensionSummary.isHasPrompts());
                response.setHasTools(extensionSummary.isHasTools());

                return response;

            } finally {
                // 清理临时目录
                deleteDirectory(tempDir.toFile());
            }

        } catch (SecurityException e) {
            log.warn("安全校验失败: {}", e.getMessage());
            throw new RuntimeException("安全校验失败: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("上传失败", e);
            throw new RuntimeException("上传失败: " + e.getMessage(), e);
        }
    }

    /**
     * 定位包根目录（manifest.json 在根目录或唯一顶层目录内）
     */
    private Path locatePackageRoot(Path tempDir) throws IOException {
        Path directManifest = tempDir.resolve("manifest.json");
        if (Files.exists(directManifest)) {
            return tempDir;
        }

        // 查找唯一顶层目录内的 manifest.json
        File[] topLevel = tempDir.toFile().listFiles(File::isDirectory);
        if (topLevel != null && topLevel.length == 1) {
            Path nested = topLevel[0].toPath().resolve("manifest.json");
            if (Files.exists(nested)) {
                return topLevel[0].toPath();
            }
        }

        throw new FileNotFoundException("找不到 manifest.json（应在包根目录或唯一顶层目录）");
    }

    /**
     * 解析 character.json 入口路径
     * 优先级: manifest.contributes.character > manifest.main > "character.json"
     */
    private String resolveCharacterEntry(Manifest manifest) {
        if (manifest.getContributes() != null
                && manifest.getContributes().getCharacter() != null
                && !manifest.getContributes().getCharacter().isBlank()) {
            return manifest.getContributes().getCharacter();
        }
        if (manifest.getMain() != null && !manifest.getMain().isBlank()) {
            return manifest.getMain();
        }
        return "character.json";
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new RuntimeException("文件为空");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.endsWith(".roxychar")) {
            throw new RuntimeException("文件必须是 .roxychar 格式");
        }

        // 50MB 限制（与计划一致）
        if (file.getSize() > 50L * 1024 * 1024) {
            throw new RuntimeException("文件大小不能超过 50MB");
        }
    }

    private String calculateSHA256(MultipartFile file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream is = file.getInputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = is.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        byte[] hashBytes = digest.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : hashBytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private void extractZip(MultipartFile file, Path targetDir) throws IOException {
        long totalSize = 0;
        int fileCount = 0;

        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;

            while ((entry = zis.getNextEntry()) != null) {
                if (++fileCount > 500) {
                    throw new RuntimeException("文件数量超过限制 (500)");
                }

                String name = entry.getName();

                // Zip Slip 防护：解析后路径必须在 targetDir 内
                Path targetPath = targetDir.resolve(name).normalize();
                if (!targetPath.startsWith(targetDir.normalize())) {
                    throw new SecurityException("检测到 Zip Slip 攻击: " + name);
                }

                // 禁止绝对路径
                if (Paths.get(name).isAbsolute()) {
                    throw new SecurityException("禁止绝对路径: " + name);
                }

                // 禁止 .. 路径
                if (name.contains("..")) {
                    throw new SecurityException("禁止 .. 路径: " + name);
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(targetPath);
                } else {
                    Files.createDirectories(targetPath.getParent());
                    try (FileOutputStream fos = new FileOutputStream(targetPath.toFile())) {
                        byte[] buffer = new byte[8192];
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            fos.write(buffer, 0, len);
                            totalSize += len;
                            if (totalSize > 50L * 1024 * 1024) {
                                throw new RuntimeException("解压后总大小超过限制 (50MB)");
                            }
                        }
                    }
                }
            }
        }
    }

    private String readFile(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new FileNotFoundException("文件不存在: " + path.getFileName());
        }
        return stripUtf8Bom(Files.readString(path));
    }

    private String stripUtf8Bom(String content) {
        if (content != null && !content.isEmpty() && content.charAt(0) == '﻿') {
            return content.substring(1);
        }
        return content;
    }

    private CharacterPackage createPackage(Manifest manifest, Long userId) {
        CharacterPackage pkg = new CharacterPackage();
        pkg.setName(manifest.getName());
        pkg.setDisplayName(manifest.getDisplayName());
        pkg.setDescription(manifest.getDescription());

        if (manifest.getAuthor() != null) {
            pkg.setAuthorName(manifest.getAuthor().getName());
            pkg.setAuthorEmail(manifest.getAuthor().getEmail());
            pkg.setAuthorUrl(manifest.getAuthor().getUrl());
        }

        pkg.setOwnerId(userId);
        pkg.setLicense(manifest.getLicense());
        pkg.setKeywords(manifest.getKeywords());
        pkg.setCategories(manifest.getCategories());

        if (manifest.getRepository() != null) {
            pkg.setRepositoryType(manifest.getRepository().getType());
            pkg.setRepositoryUrl(manifest.getRepository().getUrl());
        }

        return packageRepository.save(pkg);
    }

    private void deleteDirectory(File directory) {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            directory.delete();
        }
    }
}
