package org.example.komatoro.service;

import io.minio.*;
import io.minio.errors.*;
import org.example.komatoro.exeption.SavedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Service
public class PhotoStorageService implements IPhotoStorageService {
    private final MinioClient minioClient;
    private final String bucketName;

    public PhotoStorageService(MinioClient minioClient, @Value("${s3.bucket-name}") String bucketName) {
        this.minioClient = minioClient;
        this.bucketName = bucketName;
    }

    @Override
    public String upload(MultipartFile file, Long userId) {
        try {
            String objectName = String.format("users/%d/avatar", userId);

            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .contentType(file.getContentType())
                    .stream(file.getInputStream(), file.getSize(), 10 * 1024 * 1024)
                    .build());

            return objectName;
        } catch (IOException | ServerException | InternalException | ErrorResponseException e) {
            throw new SavedException("MinIO не смог сохранить фото");
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload file to MinIO", e);
        }
    }

    @Override
    public InputStream get(String objectName) {
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build());

        } catch (IOException | ServerException | InternalException | ErrorResponseException e) {
            throw new SavedException("MinIO не смог сохранить фото");
        } catch (Exception e) {
            throw new RuntimeException("Failed to get file from MinIO", e);
        }
    }

    @Override
    public void remove(String objectName) {
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );

        } catch (IOException | ServerException | InternalException | ErrorResponseException e) {
            throw new SavedException("MinIO не смог сохранить фото");
        } catch (Exception e) {
            throw new RuntimeException("Failed to remove file from MinIO", e);
        }
    }

    @Override
    public String getContentType(String objectName) {
        try {
            var stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );

            return stat.contentType();

        } catch (IOException | ServerException | InternalException | ErrorResponseException e) {
            throw new SavedException("MinIO не смог сохранить фото");
        } catch (Exception e) {
            throw new RuntimeException("Failed to remove file from MinIO", e);
        }
    }
}
