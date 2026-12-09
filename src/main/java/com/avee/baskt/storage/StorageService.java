package com.avee.baskt.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.UUID;

@Service
public class StorageService {

    private final S3Presigner presigner;
    private final S3Client s3;
    private final String bucket;
    private final int presignMinutes;

    public StorageService(S3Client s3,
                          @Value("${app.storage.bucket}") String bucket,
                          @Value("${app.storage.presign-minutes}") int presignMinutes,
                          @Value("${app.storage.endpoint}") String endpoint,
                          @Value("${app.storage.access-key}") String accessKey,
                          @Value("${app.storage.secret-key}") String secretKey) {
        this.s3 = s3;
        this.bucket = bucket;
        this.presignMinutes = presignMinutes;
        this.presigner = S3Presigner.builder()
                .endpointOverride(java.net.URI.create(endpoint))
                .credentialsProvider(software.amazon.awssdk.auth.credentials.StaticCredentialsProvider.create(
                        software.amazon.awssdk.auth.credentials.AwsBasicCredentials.create(accessKey, secretKey)))
                .region(software.amazon.awssdk.regions.Region.US_EAST_1)
                .serviceConfiguration(software.amazon.awssdk.services.s3.S3Configuration.builder()
                        .pathStyleAccessEnabled(true).build())
                .build();
    }

    public record PresignedUpload(String uploadUrl, String objectKey) {}

    public PresignedUpload presignPut(String prefix, String contentType) {
        String key = prefix + "/" + UUID.randomUUID() + extensionFor(contentType);
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .build();
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(presignMinutes))
                .putObjectRequest(objectRequest)
                .build();
        String url = presigner.presignPutObject(presignRequest).url().toString();
        return new PresignedUpload(url, key);
    }

    public void delete(String key) {
        s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
    }

    private static String extensionFor(String contentType) {
        return switch (contentType == null ? "" : contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> "";
        };
    }
}