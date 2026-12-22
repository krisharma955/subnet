package com.k955.subnet.service.impl;

import com.k955.subnet.service.S3StorageService;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ExternalServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.IOException;
import java.time.Duration;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class S3StorageServiceImpl implements S3StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${cloudflare.r2.bucket-name}")
    private String bucketName;

    @Override
    public String uploadFile(MultipartFile file, String directory) {
        if(file == null || file.isEmpty()) {
            throw new BadRequestException(ErrorCode.EMPTY_FILE, "Choose a file before uploading.");
        }

        String extension = getFileExtension(file.getOriginalFilename());

        String objectKey = directory.replaceAll("^/+|/+$", "")
                + "/" + UUID.randomUUID() + extension;

        try {
            String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .contentType(contentType)
                    .contentLength(file.getSize())
                    .build();

            try (var inputStream = file.getInputStream()) {
                s3Client.putObject(
                        request,
                        RequestBody.fromInputStream(inputStream, file.getSize())
                );
            }

            log.info("File uploaded successfully: {}", objectKey);

            return objectKey;

        } catch (IOException | SdkException e) {
            log.error("Failed to upload file to R2: {}", objectKey, e);
            throw new ExternalServiceException(ErrorCode.STORAGE_UPSTREAM_ERROR, HttpStatus.BAD_GATEWAY,
                    "File storage is temporarily unavailable. Try again later.", e);
        }
    }

    @Override
    public void deleteFile(String objectKey) {
        try {
            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .build();

            s3Client.deleteObject(request);

            log.info("File deleted successfully: {}", objectKey);

        } catch (SdkException e) {
            log.error("Failed to delete file from R2: {}", objectKey, e);
            throw new ExternalServiceException(ErrorCode.STORAGE_UPSTREAM_ERROR, HttpStatus.BAD_GATEWAY,
                    "File storage is temporarily unavailable. Try again later.", e);
        }
    }

    @Override
    public String generatePresignedUrl(String objectKey) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .build();

            GetObjectPresignRequest presignRequest =
                    GetObjectPresignRequest.builder()
                            .signatureDuration(Duration.ofMinutes(5))
                            .getObjectRequest(getObjectRequest)
                            .build();

            return s3Presigner.presignGetObject(presignRequest)
                    .url()
                    .toString();

        } catch (SdkException e) {
            log.error("Failed to generate download URL: {}", objectKey, e);
            throw new ExternalServiceException(ErrorCode.STORAGE_UPSTREAM_ERROR, HttpStatus.BAD_GATEWAY,
                    "File storage is temporarily unavailable. Try again later.", e);
        }
    }

    public ResponseInputStream<GetObjectResponse> downloadFile(String objectKey) {
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .build();

            return s3Client.getObject(request);

        } catch (SdkException e) {
            log.error("Failed to download file from R2: {}", objectKey, e);
            throw new ExternalServiceException(ErrorCode.STORAGE_UPSTREAM_ERROR, HttpStatus.BAD_GATEWAY,
                    "File storage is temporarily unavailable. Try again later.", e);
        }
    }

    /// Util Methods

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }

        int lastDot = fileName.lastIndexOf('.');

        if (lastDot == 0 || lastDot == fileName.length() - 1) {
            return "";
        }

        return fileName.substring(lastDot).toLowerCase();
    }

}
