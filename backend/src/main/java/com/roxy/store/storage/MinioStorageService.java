package com.roxy.store.storage;

import com.roxy.store.common.config.MinioConfig;
import io.minio.*;
import io.minio.errors.MinioException;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * MinIO 对象存储服务
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinioStorageService {

    private final MinioClient minioClient;
    private final MinioConfig minioConfig;

    /**
     * 上传文件到 MinIO private bucket
     *
     * @param objectKey 对象存储 key（路径）
     * @param file      上传的文件
     */
    public void uploadFile(String objectKey, MultipartFile file) {
        uploadFile(objectKey, file, minioConfig.getBucket().getPrivateStorage());
    }

    /**
     * 上传文件到指定 bucket
     */
    public void uploadFile(String objectKey, MultipartFile file, String bucketName) {
        try {
            ensureBucketExists(bucketName);

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectKey)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType() != null
                                    ? file.getContentType()
                                    : "application/octet-stream")
                            .build()
            );

            log.info("文件上传成功: bucket={}, key={}", bucketName, objectKey);
        } catch (Exception e) {
            log.error("文件上传失败: {}", objectKey, e);
            throw new RuntimeException("文件上传失败: " + e.getMessage(), e);
        }
    }

    /**
     * 上传流到 MinIO private bucket
     */
    public void uploadStream(String objectKey, InputStream inputStream, long size, String contentType) {
        uploadStream(objectKey, inputStream, size, contentType, minioConfig.getBucket().getPrivateStorage());
    }

    /**
     * 上传流到指定 bucket
     */
    public void uploadStream(String objectKey, InputStream inputStream, long size, String contentType, String bucketName) {
        try {
            ensureBucketExists(bucketName);

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectKey)
                            .stream(inputStream, size, -1)
                            .contentType(contentType)
                            .build()
            );

            log.info("流上传成功: bucket={}, key={}", bucketName, objectKey);
        } catch (Exception e) {
            log.error("流上传失败: {}", objectKey, e);
            throw new RuntimeException("流上传失败: " + e.getMessage(), e);
        }
    }

    /**
     * 生成预签名下载 URL（5 分钟有效期）- private bucket
     *
     * @param objectKey 对象存储 key
     * @return 预签名 URL
     */
    public String generatePresignedDownloadUrl(String objectKey) {
        return generatePresignedDownloadUrl(objectKey, 5, minioConfig.getBucket().getPrivateStorage());
    }

    /**
     * 生成预签名下载 URL
     *
     * @param objectKey     对象存储 key
     * @param expireMinutes 有效期（分钟）
     * @param bucketName    bucket 名称
     * @return 预签名 URL
     */
    public String generatePresignedDownloadUrl(String objectKey, int expireMinutes, String bucketName) {
        try {
            String url = minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(bucketName)
                            .object(objectKey)
                            .expiry(expireMinutes, TimeUnit.MINUTES)
                            .build()
            );
            log.debug("生成预签名 URL: bucket={}, key={} (有效期 {}分钟)", bucketName, objectKey, expireMinutes);
            return url;
        } catch (Exception e) {
            log.error("生成预签名 URL 失败: {}", objectKey, e);
            throw new RuntimeException("生成下载链接失败: " + e.getMessage(), e);
        }
    }

    /**
     * 删除 private bucket 中的对象
     */
    public void deleteFile(String objectKey) {
        deleteFile(objectKey, minioConfig.getBucket().getPrivateStorage());
    }

    /**
     * 删除指定 bucket 中的对象
     */
    public void deleteFile(String objectKey, String bucketName) {
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectKey)
                            .build()
            );
            log.info("文件删除成功: bucket={}, key={}", bucketName, objectKey);
        } catch (Exception e) {
            log.error("文件删除失败: {}", objectKey, e);
            throw new RuntimeException("文件删除失败: " + e.getMessage(), e);
        }
    }

    /**
     * 检查 private bucket 中对象是否存在
     */
    public boolean fileExists(String objectKey) {
        return fileExists(objectKey, minioConfig.getBucket().getPrivateStorage());
    }

    /**
     * 检查指定 bucket 中对象是否存在
     */
    public boolean fileExists(String objectKey, String bucketName) {
        try {
            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectKey)
                            .build()
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 确保 Bucket 存在，不存在则创建
     */
    private void ensureBucketExists(String bucketName) {
        try {
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder()
                            .bucket(bucketName)
                            .build()
            );

            if (!exists) {
                minioClient.makeBucket(
                        MakeBucketArgs.builder()
                                .bucket(bucketName)
                                .build()
                );
                log.info("Bucket 创建成功: {}", bucketName);
            }
        } catch (Exception e) {
            log.error("Bucket 初始化失败: {}", bucketName, e);
            throw new RuntimeException("Bucket 初始化失败: " + e.getMessage(), e);
        }
    }
}
