package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.enums.DocumentType;
import com.foxconn.smtchangeover.model.File;
import com.foxconn.smtchangeover.repository.FileRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileService {
    private final FileRepository fileRepository;

    public FileService(FileRepository fileRepository) {
        this.fileRepository = fileRepository;
    }

    public File storeFile(
            MultipartFile multipartFile,
            DocumentType documentType,
            String user
    ) {
        return fileRepository.save(
                File.builder()
                        .name(multipartFile.getOriginalFilename())
                        .size(multipartFile.getSize())
                        .contentType(multipartFile.getContentType())
                        .documentType(DocumentType.valueOf(documentType.name()))
                        .user(user)
                        .build()
        );
    }

    public File updateFile(
            MultipartFile multipartFile,
            DocumentType documentType,
            String user,
            File file
    ) {
        return fileRepository.save(
                File.builder()
                        .id(file.getId())
                        .name(multipartFile.getOriginalFilename())
                        .size(multipartFile.getSize())
                        .contentType(multipartFile.getContentType())
                        .documentType(DocumentType.valueOf(documentType.name()))
                        .user(user)
                        .build()
        );
    }
}
