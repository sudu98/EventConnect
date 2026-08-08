package com.project.eventconnect.shared.service.impl;

import com.project.eventconnect.shared.service.FileStoragePort;
import com.project.eventconnect.shared.exception.StorageException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

/**
 * {@link FileStoragePort} implementation backed by Supabase Storage via the S3-compatible API.
 *
 * <p>On startup, ensures the configured bucket exists (creates it if not).
 * All uploads return a fully-qualified public URL the frontend can use directly.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StorageService implements FileStoragePort {

    @Qualifier("supabaseS3Client")
    private final S3Client s3Client;

    @Value("${supabase.storage.bucket-name}")
    private String bucketName;

    @Value("${supabase.storage.public-url-base}")
    private String publicUrlBase;

    /**
     * Ensures the Supabase Storage bucket exists at application startup.
     * Creates the bucket if it is missing.
     */
    @PostConstruct
    public void init() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
            log.info("Supabase Storage bucket '{}' already exists.", bucketName);
        } catch (NoSuchBucketException e) {
            log.info("Supabase Storage bucket '{}' not found — creating it.", bucketName);
            s3Client.createBucket(CreateBucketRequest.builder().bucket(bucketName).build());
            log.info("Supabase Storage bucket '{}' created successfully.", bucketName);
        } catch (Exception e) {
            log.warn("Could not verify or create Supabase Storage bucket '{}': {}. Continuing application startup.", bucketName, e.getMessage());
        }
    }

    /**
     * Uploads a file to Supabase Storage and returns the full public URL.
     *
     * @param objectName desired S3 object key (path within the bucket)
     * @param file       the multipart file to upload
     * @return public URL of the uploaded object
     */
    @Override
    public String uploadFile(String objectName, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new StorageException("File cannot be null or empty");
        }

        String resolvedName = (objectName == null || objectName.isBlank())
                ? buildObjectName(file)
                : objectName;

        try {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(resolvedName)
                    .contentType(file.getContentType())
                    .contentLength(file.getSize())
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            String publicUrl = publicUrlBase + "/" + resolvedName;
            log.info("File uploaded to Supabase Storage. key={}, url={}", resolvedName, publicUrl);
            return publicUrl;

        } catch (IOException e) {
            log.error("Failed to read file input stream for object '{}': {}", resolvedName, e.getMessage(), e);
            throw new StorageException("File upload failed — could not read file: " + e.getMessage(), e);
        } catch (software.amazon.awssdk.services.s3.model.S3Exception e) {
            int statusCode = e.statusCode();
            if (statusCode == 403) {
                log.error("Supabase Storage authentication failed for object '{}'. " +
                        "Check 'supabase.storage.access-key' and 'supabase.storage.secret-key' in application.properties. " +
                        "Use the S3 Access Key from Supabase Dashboard → Project Settings → Storage → S3 Access Keys. Error: {}",
                        resolvedName, e.getMessage());
                throw new StorageException("Storage authentication failed (403). " +
                        "Invalid Supabase S3 credentials — please check your access-key and secret-key configuration.", e);
            } else if (statusCode == 404) {
                log.error("Supabase Storage bucket '{}' not found. Check 'supabase.storage.bucket-name'. Error: {}",
                        bucketName, e.getMessage());
                throw new StorageException("Storage bucket not found. Please verify bucket " +
                        "'" + bucketName + "' exists in Supabase Dashboard → Storage.", e);
            }
            log.error("Supabase S3 error (status={}) for object '{}': {}", statusCode, resolvedName, e.getMessage(), e);
            throw new StorageException("File upload to storage failed (HTTP " + statusCode + "): " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error during file upload to Supabase Storage. object='{}': {}", resolvedName, e.getMessage(), e);
            throw new StorageException("File upload failed due to unexpected error: " + e.getMessage(), e);
        }
    }

    private String buildObjectName(MultipartFile file) {
        String originalName = file != null ? file.getOriginalFilename() : null;
        String safeName = originalName == null || originalName.isBlank()
                ? "file"
                : originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return UUID.randomUUID() + "-" + safeName;
    }
}