# 核心模块: 角色包上传解析 v2.0

> 对齐 RoxyCode 当前 `CharacterPackageManager` / `CustomCharacterLoader` 的上传解析流程

## 模块目标

角色包上传解析模块负责将用户上传的 `.roxychar` 文件转换为商城可审核、可发布、可下载的版本记录。

本模块必须保证：

1. **商城能上传的包，RoxyCode CLI 一定能安装**
2. **商城解析规则与 RoxyCode 本地加载规则一致**
3. **manifest.json 和 character.json 同时校验**
4. **所有包内路径都经过安全校验**
5. **解析结果可用于安全扫描、行为画像、实时预览和下载完整性校验**

---

## 与 RoxyCode 的对齐点

RoxyCode 当前事实源：

```text
RoxyCode/
├── src/aesthetic/character/CharacterSchema.ts
├── src/aesthetic/character/custom/CustomCharacterLoader.ts
├── src/aesthetic/character/custom/CharacterPackageManager.ts
└── docs/CHARACTER_PACKAGE_SPEC.md
```

RoxyStore 必须复刻以下规则：

| 规则 | RoxyCode 行为 | RoxyStore 行为 |
|---|---|---|
| 包格式 | `.roxychar` 是 ZIP | 只接受 `.roxychar` |
| manifest 位置 | 根目录或单顶层目录 | 同样支持 |
| 包名 | `manifest.name` | 作为商城唯一包名 |
| 版本 | `manifest.version` | 作为版本唯一标识 |
| character 入口 | `manifest.contributes.character ?? manifest.main ?? "character.json"` | 同样顺序 |
| schema 校验 | ManifestSchema + CharacterSchema | 同样校验 |
| 路径规则 | 禁止绝对路径、`..`、URL、盘符 | 同样禁止 |
| i18n | 支持内联对象或相对 JSON 文件 | 同样支持 |
| assets/extensions | 解析为包内相对路径 | 校验存在性和安全性 |

---

## 关键修正

### ❌ 不再使用 manifest.slug

旧设计中出现：

```java
parsed.getManifest().getSlug()
```

这是错误的。RoxyCode manifest 中没有 `slug` 字段。

### ✅ 正确做法

```java
String packageName = parsed.getManifest().getName();
```

映射关系：

```text
RoxyStore character_packages.name = manifest.name
```

---

## 上传解析总流程

```text
用户上传 .roxychar
    ↓
1. 前端基础校验
   - 扩展名 .roxychar
   - 文件大小 <= 20MB
    ↓
2. 后端接收 MultipartFile
   - 再次校验扩展名和大小
   - 计算 SHA-256
   - 检查重复上传
    ↓
3. 创建 version 草稿记录
   - 状态: UPLOADED
   - file_sha256
   - file_size
    ↓
4. 安全解压到临时目录
   - Zip Slip 防护
   - 文件数量限制
   - 总大小限制
   - 单文件大小限制
   - 禁止危险文件类型
    ↓
5. 定位包根目录
   - manifest.json 在根目录
   - 或唯一顶层目录内有 manifest.json
    ↓
6. 读取并校验 manifest.json
   - ManifestSchema
   - manifest.name kebab-case
   - manifest.version SemVer
    ↓
7. 定位 character.json
   - manifest.contributes.character
   - fallback manifest.main
   - fallback character.json
    ↓
8. 读取并校验 character.json
   - CharacterSchema
   - character.id kebab-case
   - 必需字段完整
    ↓
9. 校验包内引用路径
   - assets
   - extensions
   - i18n 文件
   - contributes workflows/hooks/themes
    ↓
10. 生成解析结果 ParsedCharacterPackage
    - manifest
    - character
    - packageFiles
    - behaviorProfile
    - previewModel
    - extensionSummary
    ↓
11. 创建/更新 character_packages 记录
    - name = manifest.name
    - display_name = manifest.displayName
    - metadata 映射
    ↓
12. 更新 character_package_versions 记录
    - package_id
    - version = manifest.version
    - manifest_json
    - character_json
    - object_key
    - status = SCANNING
    ↓
13. 生成文件清单 character_package_files
    ↓
14. 上传原始 .roxychar 到 MinIO private bucket
    ↓
15. 触发安全扫描
    ↓
16. 清理临时文件
```

---

## 状态机

```text
UPLOADED
  ↓
PARSING
  ├── PARSE_FAILED
  ↓
SCANNING
  ├── SCAN_FAILED
  ├── REVIEW_REJECTED  (CRITICAL 风险自动拒绝)
  ↓
PENDING_REVIEW
  ↓
REVIEW_IN_PROGRESS
  ├── REVIEW_REJECTED
  ↓
APPROVED
  ↓
PUBLISHED
  ↓
OFFLINE / DELETED
```

---

## 核心数据结构

### ParsedCharacterPackage

```java
@Data
@Builder
public class ParsedCharacterPackage {
    private Manifest manifest;
    private CharacterJson character;
    private Path packageRoot;
    private String characterEntryPath;
    private List<PackageFileInfo> files;
    private BehaviorProfile behaviorProfile;
    private PreviewModel previewModel;
    private ExtensionSummary extensionSummary;
    private String readme;
}
```

### ExtensionSummary

```java
@Data
@Builder
public class ExtensionSummary {
    private boolean hasHooks;
    private boolean hasWorkflows;
    private boolean hasPrompts;
    private boolean hasTools;
    private String hooksPath;
    private List<String> workflowPaths;
    private List<String> promptPaths;
    private List<String> toolPaths;
}
```

### BehaviorProfile

```java
@Data
@Builder
public class BehaviorProfile {
    private String explanationStyle;
    private List<String> reviewFocus;
    private String riskPreference;
    private String preferredMode;
    private List<String> workflowBias;
    private List<String> responseRules;
}
```

---

## 上传控制器

```java
@RestController
@RequestMapping("/packages")
@RequiredArgsConstructor
@Tag(name = "角色包上传")
public class CharacterPackageUploadController {

    private final CharacterPackageUploadService uploadService;

    @PostMapping("/upload")
    @Operation(summary = "上传角色包")
    public ApiResponse<UploadResponse> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails user) {

        Long userId = extractUserId(user);
        UploadResponse response = uploadService.upload(file, userId);
        return ApiResponse.success(response);
    }

    @GetMapping("/versions/{versionId}/status")
    @Operation(summary = "查询解析状态")
    public ApiResponse<UploadResponse> getStatus(@PathVariable Long versionId) {
        return ApiResponse.success(uploadService.getStatus(versionId));
    }
}
```

---

## 上传服务

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class CharacterPackageUploadService {

    private final CharacterPackageParser parser;
    private final CharacterPackageRepository packageRepository;
    private final CharacterPackageVersionRepository versionRepository;
    private final CharacterPackageFileRepository fileRepository;
    private final StorageService storageService;
    private final SecurityScanService scanService;

    @Value("${upload.max-file-size}")
    private long maxFileSize;

    @Transactional
    public UploadResponse upload(MultipartFile file, Long userId) {
        validateUpload(file);

        String sha256 = calculateSha256(file);
        if (versionRepository.existsByFileSha256(sha256)) {
            throw new BusinessException(ErrorCode.PACKAGE_DUPLICATE_UPLOAD);
        }

        CharacterPackageVersion version = CharacterPackageVersion.builder()
                .status(PackageVersionStatus.UPLOADED)
                .fileSha256(sha256)
                .fileSize(file.getSize())
                .build();
        version = versionRepository.save(version);

        try {
            return parseAndStore(file, version, userId, sha256);
        } catch (Exception e) {
            log.error("角色包解析失败: versionId={}", version.getId(), e);
            version.setStatus(PackageVersionStatus.PARSE_FAILED);
            version.setErrorMessage(e.getMessage());
            versionRepository.save(version);
            throw new BusinessException(ErrorCode.PACKAGE_PARSE_FAILED, e.getMessage());
        }
    }

    private UploadResponse parseAndStore(
            MultipartFile file,
            CharacterPackageVersion version,
            Long userId,
            String sha256
    ) throws IOException {
        Path tempDir = null;

        try {
            version.setStatus(PackageVersionStatus.PARSING);
            versionRepository.save(version);

            tempDir = Files.createTempDirectory("roxystore-upload-");

            // 1. 安全解压
            SafeZipExtractor.extract(file.getInputStream(), tempDir);

            // 2. 解析并校验 manifest + character
            ParsedCharacterPackage parsed = parser.parse(tempDir);

            // 3. 校验包名所有权和版本唯一性
            validateOwnershipAndVersion(parsed, userId);

            // 4. 上传原始包到对象存储
            String objectKey = storageService.uploadPackage(file, parsed.getManifest(), sha256);

            // 5. 创建或更新包记录
            CharacterPackage pkg = upsertPackage(parsed, userId);

            // 6. 更新版本记录
            version.setPackageId(pkg.getId());
            version.setVersion(parsed.getManifest().getVersion());
            version.setManifestJson(JsonUtils.toJson(parsed.getManifest()));
            version.setCharacterJson(JsonUtils.toJson(parsed.getCharacter()));
            version.setObjectKey(objectKey);
            version.setStatus(PackageVersionStatus.SCANNING);
            versionRepository.save(version);

            // 7. 生成文件清单
            saveFileManifest(parsed, version);

            // 8. 触发扫描
            scanService.scanAsync(version.getId(), parsed.getPackageRoot());

            return UploadResponse.builder()
                    .versionId(version.getId())
                    .packageName(parsed.getManifest().getName())
                    .version(parsed.getManifest().getVersion())
                    .status(version.getStatus())
                    .message("上传成功，正在安全扫描")
                    .build();
        } finally {
            if (tempDir != null) {
                FileUtils.deleteDirectoryQuietly(tempDir);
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

    private void validateOwnershipAndVersion(ParsedCharacterPackage parsed, Long userId) {
        String packageName = parsed.getManifest().getName();
        String version = parsed.getManifest().getVersion();

        Optional<CharacterPackage> existing = packageRepository.findByName(packageName);

        if (existing.isPresent()) {
            CharacterPackage pkg = existing.get();

            if (!pkg.getOwnerId().equals(userId)) {
                throw new BusinessException(ErrorCode.PACKAGE_NAME_OWNED_BY_OTHER);
            }

            if (versionRepository.existsByPackageIdAndVersion(pkg.getId(), version)) {
                throw new BusinessException(ErrorCode.PACKAGE_VERSION_EXISTS);
            }
        }
    }
}
```

---

## Parser 设计

```java
@Service
@RequiredArgsConstructor
@Slf4j
public class CharacterPackageParser {

    private final ObjectMapper objectMapper;
    private final JsonSchemaValidator schemaValidator;
    private final PreviewModelBuilder previewModelBuilder;

    public ParsedCharacterPackage parse(Path extractedRoot) throws IOException {
        Path packageRoot = findPackageRoot(extractedRoot);

        // 1. 读取并校验 manifest
        Path manifestPath = packageRoot.resolve("manifest.json");
        JsonNode manifestJson = objectMapper.readTree(manifestPath.toFile());
        schemaValidator.validateManifest(manifestJson);
        Manifest manifest = objectMapper.treeToValue(manifestJson, Manifest.class);

        // 2. 定位 character entry
        String characterEntry = resolveCharacterEntry(manifest);
        Path characterPath = resolvePackagePath(packageRoot, characterEntry, "character entry");

        if (!Files.exists(characterPath)) {
            throw new BusinessException(ErrorCode.CHARACTER_JSON_NOT_FOUND, characterEntry);
        }

        // 3. 读取并校验 character
        JsonNode characterJson = objectMapper.readTree(characterPath.toFile());
        schemaValidator.validateCharacter(characterJson);
        CharacterJson character = objectMapper.treeToValue(characterJson, CharacterJson.class);

        // 4. 校验所有引用路径
        validateReferencedPaths(packageRoot, manifest, character);

        // 5. 生成文件清单
        List<PackageFileInfo> files = scanFiles(packageRoot);

        // 6. 提取行为画像
        BehaviorProfile behaviorProfile = extractBehaviorProfile(character);

        // 7. 生成预览模型
        PreviewModel previewModel = previewModelBuilder.build(character);

        // 8. 提取扩展摘要
        ExtensionSummary extensionSummary = extractExtensionSummary(character);

        // 9. 读取 README
        String readme = readOptionalReadme(packageRoot);

        return ParsedCharacterPackage.builder()
                .manifest(manifest)
                .character(character)
                .packageRoot(packageRoot)
                .characterEntryPath(characterEntry)
                .files(files)
                .behaviorProfile(behaviorProfile)
                .previewModel(previewModel)
                .extensionSummary(extensionSummary)
                .readme(readme)
                .build();
    }

    private Path findPackageRoot(Path extractedRoot) throws IOException {
        // manifest.json 在根目录
        if (Files.exists(extractedRoot.resolve("manifest.json"))) {
            return extractedRoot;
        }

        // 或唯一顶层目录内有 manifest.json
        try (Stream<Path> entries = Files.list(extractedRoot)) {
            List<Path> dirs = entries
                    .filter(Files::isDirectory)
                    .filter(path -> !path.getFileName().toString().startsWith("."))
                    .toList();

            if (dirs.size() == 1 && Files.exists(dirs.get(0).resolve("manifest.json"))) {
                return dirs.get(0);
            }
        }

        throw new BusinessException(ErrorCode.MANIFEST_NOT_FOUND);
    }

    private String resolveCharacterEntry(Manifest manifest) {
        if (manifest.getContributes() != null && manifest.getContributes().getCharacter() != null) {
            return manifest.getContributes().getCharacter();
        }
        if (manifest.getMain() != null) {
            return manifest.getMain();
        }
        return "character.json";
    }
}
```

---

## 路径安全校验

```java
public Path resolvePackagePath(Path baseDir, String packagePath, String label) {
    if (packagePath == null || packagePath.isBlank()) {
        throw new BusinessException(ErrorCode.INVALID_PACKAGE_PATH, label + " is empty");
    }

    // 1. 禁止 URL
    if (packagePath.matches("(?i)^https?://.*")) {
        throw new BusinessException(ErrorCode.UNSAFE_PACKAGE_PATH, packagePath);
    }

    // 2. 禁止 Unix/Windows 绝对路径
    if (packagePath.startsWith("/") || packagePath.startsWith("\\\\")) {
        throw new BusinessException(ErrorCode.UNSAFE_PACKAGE_PATH, packagePath);
    }

    // 3. 禁止 Windows 盘符路径
    if (packagePath.matches("^[a-zA-Z]:[\\\\/].*")) {
        throw new BusinessException(ErrorCode.UNSAFE_PACKAGE_PATH, packagePath);
    }

    // 4. 禁止 .. 段
    String[] segments = packagePath.split("[\\\\/]+");
    for (String segment : segments) {
        if ("..".equals(segment)) {
            throw new BusinessException(ErrorCode.UNSAFE_PACKAGE_PATH, packagePath);
        }
    }

    // 5. normalize 后必须仍在 baseDir 内
    Path resolved = baseDir.resolve(packagePath).normalize();
    Path normalizedBase = baseDir.normalize().toAbsolutePath();
    Path absoluteResolved = resolved.toAbsolutePath();

    if (!absoluteResolved.startsWith(normalizedBase)) {
        throw new BusinessException(ErrorCode.UNSAFE_PACKAGE_PATH, packagePath);
    }

    return absoluteResolved;
}
```

---

## 引用路径校验

```java
private void validateReferencedPaths(Path packageRoot, Manifest manifest, CharacterJson character) {
    // 1. manifest.contributes
    if (manifest.getContributes() != null) {
        Contributes contributes = manifest.getContributes();

        validateOptionalFile(packageRoot, contributes.getCharacter(), "contributes.character");
        validateOptionalFile(packageRoot, contributes.getHooks(), "contributes.hooks");
        validateOptionalFiles(packageRoot, contributes.getWorkflows(), "contributes.workflows");
        validateOptionalFiles(packageRoot, contributes.getThemes(), "contributes.themes");
    }

    // 2. manifest.main
    validateOptionalFile(packageRoot, manifest.getMain(), "manifest.main");

    // 3. character.assets
    if (character.getAssets() != null) {
        CharacterAssets assets = character.getAssets();
        validateOptionalFile(packageRoot, assets.getIcon(), "assets.icon");
        validateOptionalFile(packageRoot, assets.getAvatar(), "assets.avatar");
        validateOptionalFiles(packageRoot, assets.getSplashArt(), "assets.splashArt");

        if (assets.getSprites() != null) {
            validateOptionalFiles(packageRoot, assets.getSprites().getIdle(), "assets.sprites.idle");
            validateOptionalFiles(packageRoot, assets.getSprites().getThinking(), "assets.sprites.thinking");
            validateOptionalFiles(packageRoot, assets.getSprites().getSuccess(), "assets.sprites.success");
            validateOptionalFiles(packageRoot, assets.getSprites().getWarning(), "assets.sprites.warning");
            validateOptionalFiles(packageRoot, assets.getSprites().getError(), "assets.sprites.error");
        }
    }

    // 4. character.extensions
    if (character.getExtensions() != null) {
        CharacterExtensions extensions = character.getExtensions();
        validateOptionalFile(packageRoot, extensions.getHooks(), "extensions.hooks");
        validateOptionalFiles(packageRoot, extensions.getWorkflows(), "extensions.workflows");
        validateOptionalFiles(packageRoot, extensions.getTools(), "extensions.tools");

        if (extensions.getPrompts() != null) {
            validateOptionalFile(packageRoot, extensions.getPrompts().getSystemPrompt(), "extensions.prompts.systemPrompt");
            validateOptionalFile(packageRoot, extensions.getPrompts().getPlanPrompt(), "extensions.prompts.planPrompt");
            validateOptionalFile(packageRoot, extensions.getPrompts().getVerificationPrompt(), "extensions.prompts.verificationPrompt");
        }
    }

    // 5. i18n 文件路径
    if (character.getI18n() != null) {
        character.getI18n().forEach((locale, value) -> {
            if (value.isTextual()) {
                validateOptionalFile(packageRoot, value.asText(), "i18n." + locale);
            }
        });
    }
}

private void validateOptionalFile(Path packageRoot, String path, String label) {
    if (path == null || path.isBlank()) return;

    Path resolved = resolvePackagePath(packageRoot, path, label);
    if (!Files.exists(resolved)) {
        throw new BusinessException(ErrorCode.REFERENCED_FILE_NOT_FOUND, label + ": " + path);
    }
}

private void validateOptionalFiles(Path packageRoot, List<String> paths, String label) {
    if (paths == null) return;
    for (String path : paths) {
        validateOptionalFile(packageRoot, path, label);
    }
}
```

---

## 安全解压

```java
@UtilityClass
@Slf4j
public class SafeZipExtractor {

    private static final int MAX_FILE_COUNT = 500;
    private static final long MAX_ARCHIVE_SIZE = 20 * 1024 * 1024;      // 20MB 上传限制
    private static final long MAX_TOTAL_SIZE = 50 * 1024 * 1024;        // 50MB 解压后限制
    private static final long MAX_SINGLE_FILE_SIZE = 10 * 1024 * 1024;  // 10MB 单文件限制

    private static final Set<String> BLOCKED_EXTENSIONS = Set.of(
            ".exe", ".dll", ".so", ".dylib",
            ".bat", ".cmd", ".ps1", ".sh",
            ".jar", ".class"
    );

    public static void extract(InputStream inputStream, Path targetDir) throws IOException {
        int fileCount = 0;
        long totalSize = 0;
        Set<Path> seenPaths = new HashSet<>();

        try (ZipInputStream zis = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                fileCount++;
                if (fileCount > MAX_FILE_COUNT) {
                    throw new BusinessException(ErrorCode.ZIP_TOO_MANY_FILES);
                }

                String entryName = entry.getName().replace('\\', '/');
                validateEntryName(entryName);

                Path targetPath = safeResolve(targetDir, entryName);

                // 禁止重复 entry 覆盖
                if (!seenPaths.add(targetPath)) {
                    throw new BusinessException(ErrorCode.ZIP_DUPLICATE_ENTRY, entryName);
                }

                // 禁止危险扩展名
                String ext = FilenameUtils.getExtension(entryName).toLowerCase(Locale.ROOT);
                if (BLOCKED_EXTENSIONS.contains("." + ext)) {
                    throw new BusinessException(ErrorCode.DANGEROUS_FILE_TYPE, entryName);
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(targetPath);
                } else {
                    Files.createDirectories(targetPath.getParent());
                    long fileSize = extractFile(zis, targetPath);
                    totalSize += fileSize;

                    if (totalSize > MAX_TOTAL_SIZE) {
                        throw new BusinessException(ErrorCode.ZIP_TOO_LARGE);
                    }
                }

                zis.closeEntry();
            }
        }
    }

    private static void validateEntryName(String entryName) {
        if (entryName.isBlank() || entryName.contains("\0")) {
            throw new BusinessException(ErrorCode.ZIP_INVALID_ENTRY_NAME, entryName);
        }

        if (entryName.startsWith("/") || entryName.startsWith("\\")) {
            throw new BusinessException(ErrorCode.ZIP_ABSOLUTE_PATH, entryName);
        }

        if (entryName.matches("^[a-zA-Z]:[\\\\/].*")) {
            throw new BusinessException(ErrorCode.ZIP_ABSOLUTE_PATH, entryName);
        }

        for (String segment : entryName.split("/")) {
            if ("..".equals(segment)) {
                throw new BusinessException(ErrorCode.ZIP_PATH_TRAVERSAL, entryName);
            }
        }
    }

    private static Path safeResolve(Path targetDir, String entryName) {
        Path resolved = targetDir.resolve(entryName).normalize().toAbsolutePath();
        Path normalizedTarget = targetDir.normalize().toAbsolutePath();

        if (!resolved.startsWith(normalizedTarget)) {
            throw new BusinessException(ErrorCode.ZIP_SLIP_DETECTED, entryName);
        }

        return resolved;
    }
}
```

---

## 文件类型白名单

### 允许的文件类型

```java
private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
    ".json",     // manifest / character / i18n / hooks
    ".md",       // README / prompts
    ".txt",      // splash art / sprites
    ".png",      // icons / avatars
    ".jpg",
    ".jpeg",
    ".webp",
    ".yaml",     // workflows
    ".yml",
    ".toml"      // future config
);
```

### 阻断的文件类型

```java
private static final Set<String> BLOCKED_EXTENSIONS = Set.of(
    ".exe", ".dll", ".so", ".dylib",
    ".bat", ".cmd", ".ps1", ".sh",
    ".jar", ".class", ".py", ".js", ".mjs", ".cjs"
);
```

> 注意：MVP 阶段建议不允许 `.js` / `.py` 等脚本文件。未来如果支持自定义工具，需要独立权限模型和沙箱。

---

## 版本唯一性规则

```java
private void validateOwnershipAndVersion(ParsedCharacterPackage parsed, Long userId) {
    String packageName = parsed.getManifest().getName();
    String version = parsed.getManifest().getVersion();

    Optional<CharacterPackage> existing = packageRepository.findByName(packageName);

    if (existing.isEmpty()) {
        // 新包：允许创建
        return;
    }

    CharacterPackage pkg = existing.get();

    // 包名归属检查
    if (!pkg.getOwnerId().equals(userId)) {
        throw new BusinessException(ErrorCode.PACKAGE_NAME_OWNED_BY_OTHER);
    }

    // 版本唯一检查
    if (versionRepository.existsByPackageIdAndVersion(pkg.getId(), version)) {
        throw new BusinessException(ErrorCode.PACKAGE_VERSION_EXISTS);
    }
}
```

---

## 预览模型生成

上传解析阶段生成 `PreviewModel`，前端只渲染这个安全模型，不直接解释完整 `character.json`。

```java
@Service
public class PreviewModelBuilder {

    public PreviewModel build(CharacterJson character) {
        return PreviewModel.builder()
                .theme(character.getTheme())
                .splash(PreviewSplash.builder()
                        .asciiArt(character.getSplash().getAsciiArt())
                        .tagline(character.getSplash().getTagline())
                        .welcome(character.getSplash().getWelcome())
                        .build())
                .companion(character.getCompanion())
                .statusSamples(buildStatusSamples(character.getStatusText()))
                .behavior(character.getBehavior())
                .build();
    }

    private Map<String, String> buildStatusSamples(StatusTextMap statusText) {
        return Map.of(
                "thinking", statusText.getThinking(),
                "reading", renderTemplate(statusText.getReading(), "src/index.ts"),
                "running", renderTemplate(statusText.getRunning(), "pnpm test"),
                "done", statusText.getDone()
        );
    }
}
```

---

## 错误码建议

```java
public enum ErrorCode {
    UPLOAD_FILE_EMPTY,
    UPLOAD_FILE_TOO_LARGE,
    UPLOAD_INVALID_EXTENSION,
    UPLOAD_HASH_FAILED,

    ZIP_TOO_MANY_FILES,
    ZIP_TOO_LARGE,
    ZIP_FILE_TOO_LARGE,
    ZIP_ABSOLUTE_PATH,
    ZIP_PATH_TRAVERSAL,
    ZIP_SLIP_DETECTED,
    ZIP_DUPLICATE_ENTRY,
    ZIP_INVALID_ENTRY_NAME,
    DANGEROUS_FILE_TYPE,

    MANIFEST_NOT_FOUND,
    MANIFEST_INVALID_SCHEMA,
    CHARACTER_JSON_NOT_FOUND,
    CHARACTER_INVALID_SCHEMA,
    UNSAFE_PACKAGE_PATH,
    REFERENCED_FILE_NOT_FOUND,

    PACKAGE_DUPLICATE_UPLOAD,
    PACKAGE_NAME_OWNED_BY_OTHER,
    PACKAGE_VERSION_EXISTS,
    PACKAGE_PARSE_FAILED
}
```

---

## 测试策略

### 1. RoxyCode 兼容包测试

```java
@Test
void shouldParseRoxyCodeGeneratedPackage() {
    Path packageFile = fixtures.resolve("roxy-sensei.roxychar");
    ParsedCharacterPackage parsed = parser.parse(packageFile);

    assertEquals("roxy-sensei", parsed.getManifest().getName());
    assertEquals("1.2.0", parsed.getManifest().getVersion());
    assertNotNull(parsed.getCharacter());
}
```

### 2. character 入口优先级测试

```java
@Test
void contributesCharacterShouldOverrideMain() {
    Manifest manifest = Manifest.builder()
            .main("wrong.json")
            .contributes(Contributes.builder()
                    .character("characters/roxy.json")
                    .build())
            .build();

    String entry = parser.resolveCharacterEntry(manifest);
    assertEquals("characters/roxy.json", entry);
}
```

### 3. 路径安全测试

```java
@ParameterizedTest
@ValueSource(strings = {
    "../secret.txt",
    "/etc/passwd",
    "C:\\Windows\\system32",
    "http://evil.com/payload",
    "assets/../../secret.txt"
})
void shouldRejectUnsafePackagePaths(String path) {
    assertThrows(BusinessException.class, () -> {
        parser.resolvePackagePath(packageRoot, path, "test");
    });
}
```

### 4. manifest.name 作为唯一包名

```java
@Test
void shouldUseManifestNameAsPackageName() {
    ParsedCharacterPackage parsed = parser.parse(validPackage);

    CharacterPackage pkg = uploadService.upsertPackage(parsed, userId);

    assertEquals(parsed.getManifest().getName(), pkg.getName());
}
```

---

## 性能优化

1. **流式 SHA-256 计算**: 避免整包读入内存
2. **Schema 缓存**: JSON Schema 编译后缓存
3. **异步扫描**: 上传解析完成后立即返回，扫描后台执行
4. **临时目录清理**: finally 确保清理
5. **文件清单批量插入**: 降低 DB 写入次数

---

## 验收标准

- [ ] 合法 `.roxychar` 可上传并进入 `SCANNING`
- [ ] 同时校验 `manifest.json` 和 `character.json`
- [ ] `manifest.name` 映射到 `character_packages.name`
- [ ] 不再引用 `manifest.slug`
- [ ] 支持根目录 manifest 和单顶层目录 manifest
- [ ] 支持 `manifest.contributes.character` 优先级
- [ ]  unsafe path 被拒绝
- [ ] 缺失 assets/extensions/i18n 引用文件时拒绝
- [ ] ZIP Slip 攻击被阻断
- [ ] 可执行文件被阻断
- [ ] 生成 preview model
- [ ] 生成 behavior profile
- [ ] 生成 extension summary
- [ ] 上传后触发安全扫描

---

## 下一步

1. 实现 `CharacterPackageParser`
2. 实现 `SafeZipExtractor`
3. 实现 schema validator
4. 实现 preview model builder
5. 编写上传解析集成测试
