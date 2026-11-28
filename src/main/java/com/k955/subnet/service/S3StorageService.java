package com.k955.subnet.service;

import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

public interface S3StorageService {

    String uploadFile(MultipartFile file, String directory);

    void deleteFile(String objectKey);

    String generatePresignedUrl(String objectKey); //generate a temporary download URL.

    ResponseInputStream<GetObjectResponse> downloadFile(String objectKey);

}
