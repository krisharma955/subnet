package com.k955.subnet.service;

import org.springframework.web.multipart.MultipartFile;

public interface S3StorageService {

    String uploadFile(MultipartFile file, String directory);

    void deleteFile(String objectKey);

    String generatePresignedUrl(String objectKey); //generate a temporary download URL.

}
