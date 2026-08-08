package com.project.eventconnect.config.supabase_config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

/**
 * Configuration for Supabase Storage using the S3-compatible API.
 *
 * <p>Supabase Storage exposes an S3-compatible endpoint, so we use the
 * AWS SDK v2 S3Client configured to point at that endpoint instead of AWS proper.
 *
 * <p>Required properties (in application.properties):
 * <pre>
 *   supabase.storage.endpoint   = https://&lt;project-ref&gt;.supabase.co/storage/v1/s3
 *   supabase.storage.region     = ap-southeast-1   (any valid region string)
 *   supabase.storage.access-key = &lt;project-ref&gt;
 *   supabase.storage.secret-key = &lt;service-role-key&gt;
 * </pre>
 */
@Configuration
public class SupabaseStorageConfig {

    @Value("${supabase.storage.endpoint}")
    private String endpoint;

    @Value("${supabase.storage.region}")
    private String region;

    @Value("${supabase.storage.access-key}")
    private String accessKey;

    @Value("${supabase.storage.secret-key}")
    private String secretKey;

    @Bean
    public S3Client supabaseS3Client() {
        AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKey, secretKey);

        return S3Client.builder()
                .endpointOverride(URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)        // Required for Supabase S3 compatibility
                                .checksumValidationEnabled(false)    // Supabase does not support AWS checksum headers
                                .build()
                )
                .build();
    }
}
