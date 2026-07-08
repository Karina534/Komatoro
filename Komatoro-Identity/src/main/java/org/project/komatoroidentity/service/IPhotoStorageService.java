package org.project.komatoroidentity.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

public interface IPhotoStorageService {
    String upload(MultipartFile file, Long userId);
    InputStream get(String objectName);
    void remove(String objectName);
    String getContentType(String objectName);
}
