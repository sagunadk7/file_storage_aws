package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.config.S3PresignerConfig.AwsBucketName;
import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.entity.Folder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URL;
import java.time.Duration;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AwsS3PresignedService {

    private final S3Presigner presigner;
    private final AwsBucketName awsBucketName;
    private final S3Client s3Client;

    public PresignedPutObjectRequest generateUploadUrl(String key, Long fileSize,String contentType, Duration expiration){
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(awsBucketName.name())
                .key(key)
                .contentType(contentType)
                .contentLength(fileSize)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(expiration)
                .putObjectRequest(objectRequest)
                .build();

        return presigner.presignPutObject(presignRequest);
    }

    public URL generateDownloadUrl(String key, Duration expiration){
        GetObjectRequest objectRequest = GetObjectRequest.builder()
                .bucket(awsBucketName.name())
                .key(key)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(expiration)
                .getObjectRequest(objectRequest)
                .build();

        return presigner.presignGetObject(presignRequest).url();
    }

    public void deleteUploadObject(File file){
        s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(awsBucketName.name())
                .key(file.getS3Key())
                .build());
    }

    public boolean verifyUploadObject(File file){
        try{
            HeadObjectResponse response = s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(awsBucketName.name())
                    .key(file.getS3Key())
                    .build());
            return Objects.equals(response.contentLength(), file.getSizeBytes())
                    && response.contentType() != null
                    && response.contentType().equalsIgnoreCase(file.getMimeType()) ;
        }catch (S3Exception exception){
            if(exception.statusCode() == 404 ) return false;
            throw exception;
        }
    }

}
