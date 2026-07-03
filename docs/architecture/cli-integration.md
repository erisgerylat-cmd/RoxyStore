# RoxyCode CLI 集成文档

> RoxyStore 与 RoxyCode CLI 的 API 对接与安装流程

## 概述

本文档定义 RoxyCode CLI 如何与 RoxyStore 商城交互，实现角色包的搜索、浏览、下载和安装。

---

## 设计原则

1. **商城是发现平台，CLI 是安装器**  
   商城负责展示、搜索、审核；CLI 负责下载、校验、安装

2. **双重验证**  
   商城扫描通过 ≠ 本地直接信任。CLI 必须本地再次校验

3. **权限二次确认**  
   含 hooks/workflows/tools 的包，CLI 安装时必须向用户确认

4. **SHA-256 强制校验**  
   下载后必须校验文件完整性

---

## CLI 命令设计

### 基础命令

```bash
# 搜索角色包
/character search <keyword>
/character search teacher --style=teaching --risk=conservative

# 打开商城
/character store

# 查看包详情
/character info <package-name>
/character info roxy-sensei

# 安装角色包
/character install <package-name>
/character install <package-name>@<version>
/character install <package-name> --global
/character install-url <download-url>

# 更新角色包
/character update <package-name>
/character upgrade-all

# 列出已安装包
/character packages
/character packages --global

# 卸载
/character uninstall <package-name>
```

---

## API 端点设计

### 1. 搜索角色包

**请求**:
```http
GET /api/packages?q=teacher&style=teaching&risk=conservative&page=1&size=20
```

**查询参数**:
| 参数 | 类型 | 说明 |
|---|---|---|
| `q` | string | 关键词搜索 |
| `style` | string | behavior.explanationStyle 筛选 |
| `risk` | string | behavior.riskPreference 筛选 |
| `type` | string | metadata.characterType 筛选 |
| `rating` | string | ageRating 筛选 |
| `official` | boolean | 只显示官方认证 |
| `sort` | string | `downloads` / `created` / `updated` |
| `page` | int | 页码（从 1 开始）|
| `size` | int | 每页数量 |

**响应**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 42,
    "page": 1,
    "size": 20,
    "items": [
      {
        "name": "roxy-sensei",
        "displayName": "洛琪希老师",
        "description": "温柔耐心的编程导师",
        "latestVersion": "1.2.0",
        "characterType": "teacher",
        "ageRating": "everyone",
        "totalDownloads": 12345,
        "badges": ["PURE_CHARACTER", "OFFICIAL_VERIFIED"],
        "author": {
          "name": "tanghao",
          "url": "https://github.com/tanghao"
        },
        "behavior": {
          "explanationStyle": "teaching",
          "riskPreference": "conservative"
        },
        "icon": "https://cdn.roxystore.dev/icons/roxy-sensei.png",
        "createdAt": "2026-06-01T00:00:00Z",
        "updatedAt": "2026-07-02T00:00:00Z"
      }
    ]
  },
  "timestamp": 1719936000000
}
```

---

### 2. 获取包详情

**请求**:
```http
GET /api/packages/{name}
```

**响应**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "name": "roxy-sensei",
    "displayName": "洛琪希老师",
    "description": "来自《无职转生》的蓝发魔法师，温柔耐心的编程导师",
    "author": {
      "name": "tanghao",
      "email": "tanghao@example.com",
      "url": "https://github.com/tanghao"
    },
    "repository": {
      "type": "git",
      "url": "https://github.com/roxycode/character-roxy-sensei"
    },
    "license": "MIT",
    "keywords": ["anime", "teacher", "mushoku-tensei"],
    "categories": ["anime", "teaching"],
    "characterType": "teacher",
    "ageRating": "everyone",
    "latestVersion": "1.2.0",
    "totalDownloads": 12345,
    "favoriteCount": 567,
    "isOfficial": true,
    "versions": [
      {
        "version": "1.2.0",
        "status": "PUBLISHED",
        "publishedAt": "2026-07-02T00:00:00Z",
        "downloadCount": 5000,
        "scanReport": {
          "riskLevel": "SAFE",
          "score": 100,
          "badges": ["PURE_CHARACTER", "OFFICIAL_VERIFIED"]
        }
      },
      {
        "version": "1.1.0",
        "status": "PUBLISHED",
        "publishedAt": "2026-06-15T00:00:00Z",
        "downloadCount": 7345
      }
    ],
    "readme": "# Roxy Sensei\n\n温柔耐心的编程导师...",
    "preview": {
      "theme": { ... },
      "splash": { ... },
      "companion": { ... }
    },
    "createdAt": "2026-06-01T00:00:00Z",
    "updatedAt": "2026-07-02T00:00:00Z"
  }
}
```

---

### 3. 获取版本列表

**请求**:
```http
GET /api/packages/{name}/versions
```

**响应**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "packageName": "roxy-sensei",
    "versions": [
      {
        "version": "1.2.0",
        "status": "PUBLISHED",
        "publishedAt": "2026-07-02T00:00:00Z",
        "fileSize": 1024000,
        "downloadCount": 5000,
        "scanReport": {
          "riskLevel": "SAFE",
          "score": 100,
          "badges": ["PURE_CHARACTER"],
          "hasHooks": false,
          "hasWorkflows": false,
          "hasPrompts": false,
          "hasTools": false
        }
      }
    ]
  }
}
```

---

### 4. 请求下载 (关键接口)

**请求**:
```http
POST /api/packages/{name}/versions/{version}/download
Authorization: Bearer {token}  # 可选，未登录用户也可下载
```

**请求体**: (可选)
```json
{
  "clientVersion": "0.2.0",
  "platform": "win32"
}
```

**响应**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "downloadUrl": "https://cdn.roxystore.dev/packages/roxy-sensei-1.2.0.roxychar?signature=...",
    "expiresAt": "2026-07-03T12:05:00Z",
    "sha256": "a3b5c8d9e2f1...",
    "size": 1024000,
    "manifest": {
      "name": "roxy-sensei",
      "version": "1.2.0",
      "displayName": "洛琪希老师",
      "description": "...",
      "author": { ... },
      "engines": {
        "roxycode": ">=0.2.0"
      }
    },
    "risk": {
      "level": "SAFE",
      "badges": ["PURE_CHARACTER", "OFFICIAL_VERIFIED"],
      "hasHooks": false,
      "hasWorkflows": false,
      "hasPrompts": false,
      "hasTools": false,
      "warnings": []
    }
  }
}
```

**关键字段说明**:

| 字段 | 说明 |
|---|---|
| `downloadUrl` | 预签名 URL，5 分钟有效 |
| `expiresAt` | URL 过期时间 |
| `sha256` | 文件 SHA-256 校验和（必须） |
| `size` | 文件大小（字节） |
| `manifest` | manifest.json 快照 |
| `risk` | 安全扫描报告摘要 |
| `risk.warnings` | 需要用户注意的风险项 |

---

### 5. 记录下载事件

**请求**:
```http
POST /api/packages/{name}/versions/{version}/download-complete
Authorization: Bearer {token}
```

**请求体**:
```json
{
  "success": true,
  "sha256Verified": true,
  "installed": true
}
```

**响应**:
```json
{
  "code": 200,
  "message": "success"
}
```

**说明**: 下载完成后，CLI 可选地通知商城，用于统计准确的下载完成率。

---

## RoxyCode CLI 安装流程

### 完整流程

```text
用户执行: /character install roxy-sensei
    ↓
1. CLI 调用 GET /api/packages/roxy-sensei
   获取包详情和最新版本
    ↓
2. CLI 检查 manifest.engines.roxycode 兼容性
   如果不兼容 → 警告并退出
    ↓
3. CLI 调用 POST /api/packages/roxy-sensei/versions/1.2.0/download
   获取下载 URL、SHA-256、风险信息
    ↓
4. CLI 展示风险摘要
   如果 hasHooks/hasWorkflows/hasTools → 要求用户确认
    ↓
5. 用户确认后，CLI 下载 .roxychar 文件
   显示进度条
    ↓
6. 下载完成后，CLI 计算本地 SHA-256
   与商城返回的 sha256 比对
   不一致 → 拒绝安装并报错
    ↓
7. SHA-256 校验通过 → CLI 本地再次运行安全扫描
   - 解压到临时目录
   - 运行 SafeZipExtractor（Zip Slip 防护）
   - 运行 CharacterSchema 校验
   - 运行轻量安全扫描（路径、扩展名、可执行文件）
    ↓
8. 本地扫描通过 → 调用 CharacterPackageManager.installPackage()
   安装到 .roxycode/characters/ 或 ~/.roxycode/characters/
    ↓
9. 安装成功 → CLI 输出成功消息
   显示角色 ID 和下一步命令: /character <id>
    ↓
10. (可选) CLI 调用 POST .../download-complete
    通知商城下载完成
```

---

### 核心代码示例 (TypeScript)

```typescript
// RoxyCode CLI: src/commands/builtin/characterStore.ts

async function installFromStore(packageName: string, options: InstallOptions) {
  const spinner = ora(`正在获取 ${packageName} 信息...`).start();

  try {
    // 1. 获取包详情
    const packageInfo = await storeApi.getPackage(packageName);
    const latestVersion = packageInfo.latestVersion;

    // 2. 检查兼容性
    const engines = packageInfo.versions[0].manifest.engines;
    if (engines?.roxycode && !satisfies(ROXYCODE_VERSION, engines.roxycode)) {
      spinner.fail(`${packageName} 需要 RoxyCode ${engines.roxycode}，当前版本 ${ROXYCODE_VERSION}`);
      return;
    }

    // 3. 获取下载信息
    spinner.text = '正在请求下载...';
    const downloadInfo = await storeApi.requestDownload(packageName, latestVersion);

    // 4. 风险提示
    spinner.stop();
    if (downloadInfo.risk.level !== 'SAFE') {
      console.log(chalk.yellow('\n⚠️  安全风险提示:'));
      console.log(chalk.yellow(`  风险等级: ${downloadInfo.risk.level}`));
      console.log(chalk.yellow(`  徽章: ${downloadInfo.risk.badges.join(', ')}`));
      
      if (downloadInfo.risk.hasHooks) {
        console.log(chalk.yellow('  此角色包包含 Hooks，可能在特定事件自动执行命令'));
      }
      if (downloadInfo.risk.hasWorkflows) {
        console.log(chalk.yellow('  此角色包包含 Workflows，可能自动编排多步骤任务'));
      }
      
      if (downloadInfo.risk.warnings.length > 0) {
        console.log(chalk.yellow('\n  具体风险:'));
        downloadInfo.risk.warnings.forEach(w => console.log(chalk.yellow(`    - ${w}`)));
      }
      
      const confirm = await askUserConfirmation('\n是否继续安装?');
      if (!confirm) {
        console.log('安装已取消');
        return;
      }
    }

    // 5. 下载文件
    spinner.start(`正在下载 ${packageName}@${latestVersion}...`);
    const tempFile = await downloadWithProgress(downloadInfo.downloadUrl, (progress) => {
      spinner.text = `正在下载 ${packageName}@${latestVersion} (${progress}%)`;
    });

    // 6. SHA-256 校验
    spinner.text = '正在校验文件完整性...';
    const localSha256 = await calculateSha256(tempFile);
    
    if (localSha256 !== downloadInfo.sha256) {
      spinner.fail('文件校验失败: SHA-256 不匹配');
      await fs.unlink(tempFile);
      throw new Error('Downloaded file SHA-256 mismatch');
    }

    // 7. 本地安全扫描
    spinner.text = '正在进行本地安全扫描...';
    const localScanResult = await runLocalSecurityScan(tempFile);
    
    if (localScanResult.critical) {
      spinner.fail('本地安全扫描发现严重风险');
      await fs.unlink(tempFile);
      throw new Error('Local security scan blocked installation');
    }

    // 8. 安装
    spinner.text = '正在安装...';
    const installResult = await characterPackageManager.installPackage(tempFile, {
      global: options.global,
      force: options.force,
    });

    // 9. 成功
    spinner.succeed(`${packageName}@${latestVersion} 安装成功`);
    console.log(chalk.green(`\n角色 ID: ${installResult.character.id}`));
    console.log(chalk.dim(`下一步: /character ${installResult.character.id}`));

    // 10. 通知商城
    await storeApi.downloadComplete(packageName, latestVersion, {
      success: true,
      sha256Verified: true,
      installed: true,
    }).catch(() => {
      // 静默失败，不影响用户体验
    });

  } catch (error) {
    spinner.fail(`安装失败: ${error.message}`);
    throw error;
  }
}
```

---

## 本地安全扫描

CLI 必须在安装前本地再次扫描，不能完全信任商城：

```typescript
async function runLocalSecurityScan(packagePath: string): Promise<LocalScanResult> {
  const tempDir = await fs.mkdtemp(path.join(os.tmpdir(), 'roxycode-scan-'));
  
  try {
    // 1. 安全解压
    await SafeZipExtractor.extract(packagePath, tempDir);
    
    // 2. 读取 manifest 和 character
    const manifest = await readManifest(tempDir);
    const character = await readCharacter(tempDir, manifest);
    
    // 3. Schema 校验
    ManifestSchema.parse(manifest);
    CharacterSchema.parse(character);
    
    // 4. 路径安全校验
    const risks: string[] = [];
    
    if (character.assets) {
      for (const assetPath of Object.values(character.assets).flat()) {
        if (!isValidPackagePath(assetPath, tempDir)) {
          risks.push(`Unsafe asset path: ${assetPath}`);
        }
      }
    }
    
    if (character.extensions) {
      // 检查 hooks/workflows/prompts/tools 路径
      // ...
    }
    
    // 5. 可执行文件检测
    const files = await glob('**/*', { cwd: tempDir });
    for (const file of files) {
      const fullPath = path.join(tempDir, file);
      const stat = await fs.stat(fullPath);
      
      if (stat.isFile()) {
        const ext = path.extname(file);
        if (['.exe', '.dll', '.so', '.dylib', '.sh', '.bat', '.cmd', '.ps1'].includes(ext)) {
          return { critical: true, reason: `Executable file detected: ${file}` };
        }
      }
    }
    
    return { critical: false, warnings: risks };
    
  } finally {
    await fs.rm(tempDir, { recursive: true, force: true });
  }
}
```

---

## 预签名 URL 生成

后端实现：

```java
@Service
@RequiredArgsConstructor
public class DownloadService {
    
    private final StorageService storageService;
    private final PackageVersionRepository versionRepository;
    private final UserBehaviorEventRepository behaviorRepository;
    
    public DownloadInfo requestDownload(String packageName, String version, Long userId) {
        // 1. 查找版本
        PackageVersion packageVersion = versionRepository
                .findByPackageNameAndVersion(packageName, version)
                .orElseThrow(() -> new BusinessException(ErrorCode.VERSION_NOT_FOUND));
        
        // 2. 检查状态
        if (packageVersion.getStatus() != PackageVersionStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.VERSION_NOT_PUBLISHED);
        }
        
        // 3. 生成预签名 URL (5 分钟有效)
        String downloadUrl = storageService.presignedGetUrl(
                packageVersion.getObjectKey(),
                Duration.ofMinutes(5)
        );
        
        // 4. 记录下载事件
        behaviorRepository.save(UserBehaviorEvent.builder()
                .userId(userId)
                .eventType("DOWNLOAD_REQUESTED")
                .packageId(packageVersion.getPackageId())
                .versionId(packageVersion.getId())
                .build());
        
        // 5. 构建响应
        return DownloadInfo.builder()
                .downloadUrl(downloadUrl)
                .expiresAt(Instant.now().plus(Duration.ofMinutes(5)))
                .sha256(packageVersion.getFileSha256())
                .size(packageVersion.getFileSize())
                .manifest(JsonUtils.fromJson(packageVersion.getManifestJson(), Manifest.class))
                .risk(buildRiskInfo(packageVersion))
                .build();
    }
    
    private RiskInfo buildRiskInfo(PackageVersion version) {
        SecurityScanReport report = version.getScanReport();
        
        return RiskInfo.builder()
                .level(report.getRiskLevel())
                .badges(JsonUtils.fromJson(report.getBadgesJson(), List.class))
                .hasHooks(report.isHasHooks())
                .hasWorkflows(report.isHasWorkflows())
                .hasPrompts(report.isHasPrompts())
                .hasTools(report.isHasTools())
                .warnings(extractWarnings(report))
                .build();
    }
}
```

---

## MinIO 预签名实现

```java
@Service
@RequiredArgsConstructor
public class MinIOStorageService implements StorageService {
    
    private final MinioClient minioClient;
    
    @Value("${minio.bucket.private}")
    private String privateBucket;
    
    @Override
    public String presignedGetUrl(String objectKey, Duration expiry) {
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(privateBucket)
                            .object(objectKey)
                            .expiry((int) expiry.getSeconds(), TimeUnit.SECONDS)
                            .build()
            );
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.STORAGE_ERROR, e.getMessage());
        }
    }
}
```

---

## 错误处理

### 1. 包不存在

```json
{
  "code": 404,
  "message": "Package not found: roxy-sensei",
  "timestamp": 1719936000000
}
```

### 2. 版本不兼容

```json
{
  "code": 400,
  "message": "This package requires RoxyCode >=0.3.0, but you have 0.2.0",
  "data": {
    "requiredVersion": ">=0.3.0",
    "currentVersion": "0.2.0"
  }
}
```

### 3. 下载链接过期

```json
{
  "code": 410,
  "message": "Download link expired. Please request a new one.",
  "timestamp": 1719936000000
}
```

### 4. SHA-256 不匹配

CLI 本地处理，不调用 API，直接删除文件并报错。

---

## 限流策略

```java
@RestController
@RequestMapping("/api/packages")
public class PackageController {
    
    @RateLimiter(key = "download", rate = 10, per = "1m")  // 每分钟 10 次
    @PostMapping("/{name}/versions/{version}/download")
    public ApiResponse<DownloadInfo> requestDownload(
            @PathVariable String name,
            @PathVariable String version,
            @AuthenticationPrincipal UserDetails user) {
        
        Long userId = user != null ? extractUserId(user) : null;
        DownloadInfo info = downloadService.requestDownload(name, version, userId);
        return ApiResponse.success(info);
    }
}
```

---

## 分析与统计

### 下载漏斗

```text
请求下载 (download_requested) → 100%
下载完成 (download_complete) → ~85%
SHA-256 校验通过 → ~83%
本地扫描通过 → ~80%
安装成功 (installed) → ~78%
```

### 记录的事件

| 事件类型 | 说明 |
|---|---|
| `SEARCH` | 搜索关键词 |
| `VIEW` | 查看包详情 |
| `DOWNLOAD_REQUESTED` | 请求下载 |
| `DOWNLOAD_COMPLETE` | 下载完成 |
| `FAVORITE` | 收藏 |
| `UNFAVORITE` | 取消收藏 |

---

## 下一步

1. ✅ 定义 API 端点
2. ⬜ 实现后端下载服务
3. ⬜ 实现 RoxyCode CLI `/character install`
4. ⬜ 实现 SHA-256 强制校验
5. ⬜ 实现本地安全扫描
6. ⬜ 实现风险提示 UI
7. ⬜ 集成测试：端到端安装流程
