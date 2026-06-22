package org.example.komatoro.service;

import java.io.IOException;
import java.io.InputStream;

import lombok.extern.slf4j.Slf4j;
import org.example.komatoro.exeption.S3Exception;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

@Slf4j
@Service
public class PhotoStorageService implements IPhotoStorageService {
    private final S3Client s3Client;
    private final String bucketName;

    public PhotoStorageService(S3Client s3Client, @Value("${s3.bucket-name}") String bucketName) {
        this.s3Client = s3Client;
        this.bucketName = bucketName;
    }

    @Override
    public String upload(MultipartFile file, Long userId) {
        try {
            String objectName = String.format("users/%d/avatar", userId);

            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectName)
                    .contentType(file.getContentType())
                    .build();

            s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

            return objectName;
        } catch (IOException | SdkException e) {
            log.error("Failed to upload file to S3", e);
            throw new S3Exception("file.s3.save.failed");
        } catch (Exception e) {
            log.error("Failed to upload file to S3", e);
            throw new RuntimeException("Failed to upload file to S3", e);
        }
    }

    @Override
    public InputStream get(String objectName) {
        try {
            ResponseInputStream<GetObjectResponse> response = s3Client.getObject(GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectName)
                    .build());

            return response;
        } catch (NoSuchKeyException e) {
            log.warn("Failed to get file from S3, key name doesn't exist", e);
            return null;
        } catch (SdkException e) {
            log.error("Failed to get file to S3", e);
            throw new S3Exception("file.s3.get.failed");
        } catch (Exception e) {
            log.error("Failed to get file to S3", e);
            throw new RuntimeException("Failed to get file from S3", e);
        }
    }

    @Override
    public void remove(String objectName) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectName)
                    .build());
        } catch (SdkException e) {
            log.error("Failed to remove file to S3", e);
            throw new S3Exception("file.s3.remove.failed");
        } catch (Exception e) {
            log.error("Failed to remove file to S3", e);
            throw new RuntimeException("Failed to remove file from S3", e);
        }
    }

    @Override
    public String getContentType(String objectName) {
        try {
            HeadObjectResponse response = s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectName)
                    .build());

            return response.contentType();
        } catch (NoSuchKeyException e) {
            log.warn("Failed to get content type from S3 because object does not exist: bucket={}, key={}", bucketName, objectName);
            return null;
        } catch (SdkException e) {
            log.error("Failed to get content type file to S3", e);
            throw new S3Exception("file.s3.get.failed");
        } catch (Exception e) {
            log.error("Failed to get content type file to S3", e);
            throw new RuntimeException("Failed to get file metadata from S3", e);
        }
    }
}
