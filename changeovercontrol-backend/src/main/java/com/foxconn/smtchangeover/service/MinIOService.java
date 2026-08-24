package com.foxconn.smtchangeover.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public class MinIOService {

    public Object uploadFile(String subfolder, String prefixName, MultipartFile file) {
        throw new UnsupportedOperationException("MinIO not configured.");
    }

    public InputStream downloadFile(String objectName) {
        throw new UnsupportedOperationException("MinIO not configured.");
    }

    public String getPresignedUrlForDownload(String objectName) {
        throw new UnsupportedOperationException("MinIO not configured.");
    }

    public Object updateFile(String folder, String prefixName, MultipartFile multipartFile, String objectName) {
        throw new UnsupportedOperationException("MinIO not configured.");
    }
}
