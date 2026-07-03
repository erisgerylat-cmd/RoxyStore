package com.roxy.store.character_package.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roxy.store.character_package.domain.CharacterPackage;
import com.roxy.store.character_package.domain.CharacterPackageVersion;
import com.roxy.store.character_package.domain.Manifest;
import com.roxy.store.character_package.dto.UploadResponse;
import com.roxy.store.character_package.repository.CharacterPackageRepository;
import com.roxy.store.character_package.repository.CharacterPackageVersionRepository;
import com.roxy.store.common.validator.JsonSchemaValidator;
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

                // 5. 读取并校验 manifest.json
                String manifestContent = readFile(tempDir.resolve("manifest.json"));
                schemaValidator.validate(manifestContent, "schemas/character-package-manifest.schema.json");

                Manifest manifest = objectMapper.readValue(manifestContent, Manifest.class);

                // 6. 读取并校验 character.json
                String characterPath = manifest.getContributes() != null && manifest.getContributes().getCharacter() != null
                        ? manifest.getContributes().getCharacter()
                        : "character.json";
                String characterContent = readFile(tempDir.resolve(characterPath));
                schemaValidator.validate(characterContent, "schemas/character.schema.json");

                // 7. 创建或获取 CharacterPackage
                CharacterPackage pkg = packageRepository.findByName(manifest.getName())
                        .orElseGet(() -> createPackage(manifest, userId));

                // 8. 检查版本是否已存在
                if (versionRepository.existsByPackageIdAndVersion(pkg.getId(), manifest.getVersion())) {
                    throw new RuntimeException("版本 " + manifest.getVersion() + " 已存在");
                }

                // 9. 创建 CharacterPackageVersion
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

                // 10. 构建响应
                UploadResponse response = new UploadResponse();
                response.setVersionId(version.getId());
                response.setStatus("UPLOADED");
                response.setMessage("上传成功，等待扫描");
                response.setPackageName(manifest.getName());
                response.setVersion(manifest.getVersion());

                return response;

            } finally {
                // 清理临时目录
                deleteDirectory(tempDir.toFile());
            }

        } catch (Exception e) {
            log.error("上传失败", e);
            throw new RuntimeException("上传失败: " + e.getMessage(), e);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new RuntimeException("文件为空");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.endsWith(".roxychar")) {
            throw new RuntimeException("文件必须是 .roxychar 格式");
        }

        // 20MB 限制
        if (file.getSize() > 20 * 1024 * 1024) {
            throw new RuntimeException("文件大小不能超过 20MB");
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
        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            int fileCount = 0;

            while ((entry = zis.getNextEntry()) != null) {
                if (++fileCount > 500) {
                    throw new RuntimeException("文件数量超过限制 (500)");
                }

                String name = entry.getName();

                // Zip Slip 防护
                Path targetPath = targetDir.resolve(name).normalize();
                if (!targetPath.startsWith(targetDir.normalize())) {
                    throw new RuntimeException("检测到 Zip Slip 攻击: " + name);
                }

                // 禁止绝对路径
                if (Paths.get(name).isAbsolute()) {
                    throw new RuntimeException("禁止绝对路径: " + name);
                }

                // 禁止 .. 路径
                if (name.contains("..")) {
                    throw new RuntimeException("禁止 .. 路径: " + name);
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
        return Files.readString(path);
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
