package com.foxconn.smtchangeover;

import com.foxconn.smtchangeover.model.File;

import java.time.LocalDateTime;

public record FileDTO(
        Long id,
        String name,
        Long size,
        LocalDateTime uploadDate,
        String miniIOObjectName,
        String user
) {
    public static FileDTO fromEntity(File file) {
        if (file == null) {
            return null;
        }

        return new FileDTO(
                file.getId(),
                file.getName(),
                file.getSize(),
                file.getUploadDate(),
                file.getMiniIOObjectName(),
                file.getUser()
        );
    }
}