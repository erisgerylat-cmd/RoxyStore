package com.roxy.store.character_package.util;

import lombok.extern.slf4j.Slf4j;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 角色包路径安全校验器
 * 与 RoxyCode CustomCharacterLoader 保持一致的路径安全规则
 */
@Slf4j
public class PackagePathValidator {

    /**
     * 校验并解析包内路径
     *
     * @param baseDir 包根目录
     * @param packagePath 包内相对路径
     * @return 解析后的安全路径
     * @throws SecurityException 如果路径不安全
     */
    public static Path resolvePackagePath(Path baseDir, String packagePath) {
        if (packagePath == null || packagePath.trim().isEmpty()) {
            throw new SecurityException("路径不能为空");
        }

        String normalizedPath = packagePath.trim();

        // 1. 禁止 URL
        if (normalizedPath.matches("(?i)^https?://.*")) {
            log.warn("检测到 URL 路径: {}", packagePath);
            throw new SecurityException("禁止使用 URL 路径: " + packagePath);
        }

        // 2. 禁止绝对路径 (Unix-style)
        if (normalizedPath.startsWith("/")) {
            log.warn("检测到绝对路径: {}", packagePath);
            throw new SecurityException("禁止使用绝对路径: " + packagePath);
        }

        // 3. 禁止 UNC 路径 (Windows network paths)
        if (normalizedPath.startsWith("\\\\")) {
            log.warn("检测到 UNC 路径: {}", packagePath);
            throw new SecurityException("禁止使用 UNC 路径: " + packagePath);
        }

        // 4. 禁止 Windows 盘符
        if (normalizedPath.matches("^[a-zA-Z]:[\\\\/].*")) {
            log.warn("检测到 Windows 盘符路径: {}", packagePath);
            throw new SecurityException("禁止使用 Windows 盘符: " + packagePath);
        }

        // 5. 禁止 .. 路径段 (路径穿越)
        String[] segments = normalizedPath.split("[\\\\/]+");
        for (String segment : segments) {
            if ("..".equals(segment)) {
                log.warn("检测到路径穿越: {}", packagePath);
                throw new SecurityException("禁止使用 .. 路径穿越: " + packagePath);
            }
        }

        // 6. 解析路径并验证仍在 baseDir 内
        try {
            Path resolved = baseDir.resolve(normalizedPath).normalize();
            if (!resolved.startsWith(baseDir.normalize())) {
                log.warn("路径解析后超出基准目录: {} -> {}", packagePath, resolved);
                throw new SecurityException("路径超出包目录范围: " + packagePath);
            }
            return resolved;
        } catch (Exception e) {
            log.error("路径解析失败: {}", packagePath, e);
            throw new SecurityException("无效的路径: " + packagePath);
        }
    }

    /**
     * 校验路径是否安全（不解析，仅校验规则）
     */
    public static void validatePathSafety(String packagePath) {
        if (packagePath == null || packagePath.trim().isEmpty()) {
            throw new SecurityException("路径不能为空");
        }

        String normalizedPath = packagePath.trim();

        // 应用相同的规则
        if (normalizedPath.matches("(?i)^https?://.*")) {
            throw new SecurityException("禁止使用 URL 路径: " + packagePath);
        }

        if (normalizedPath.startsWith("/") || normalizedPath.startsWith("\\\\")) {
            throw new SecurityException("禁止使用绝对路径: " + packagePath);
        }

        if (normalizedPath.matches("^[a-zA-Z]:[\\\\/].*")) {
            throw new SecurityException("禁止使用 Windows 盘符: " + packagePath);
        }

        String[] segments = normalizedPath.split("[\\\\/]+");
        for (String segment : segments) {
            if ("..".equals(segment)) {
                throw new SecurityException("禁止使用 .. 路径穿越: " + packagePath);
            }
        }
    }

    /**
     * 批量校验路径列表
     */
    public static void validatePaths(Iterable<String> paths) {
        if (paths == null) {
            return;
        }
        for (String path : paths) {
            if (path != null && !path.isEmpty()) {
                validatePathSafety(path);
            }
        }
    }
}
