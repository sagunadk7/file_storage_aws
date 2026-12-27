package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.config.S3PresignerConfig.AwsBucketName;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AwsS3PresignedService {

    private final S3Presigner presigner;
    private final AwsBucketName awsBucketName;
    private final S3Client s3Client;

    public PresignedPutObjectRequest generateUploadUrl(String key, String contentType, Duration expiration){
        PutObjectRequest objectRequest = PutObjectRequest.builder()
                .bucket(awsBucketName.name())
                .key(key)
                .contentType(contentType)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(expiration)
                .putObjectRequest(objectRequest)
                .build();

        return presigner.presignPutObject(presignRequest);
    }

    public PresignedGetObjectRequest generateDownloadUrl(String key, Duration expiration){
        GetObjectRequest objectRequest = GetObjectRequest.builder()
                .bucket(awsBucketName.name())
                .key(key)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(expiration)
                .getObjectRequest(objectRequest)
                .build();

        return presigner.presignGetObject(presignRequest);
    }

    public boolean objectExists(String key){
        try{
            HeadObjectResponse headObjectResponse = s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(awsBucketName.name())
                    .key(key)
                    .build());
            return true;
        } catch (NoSuchKeyException e){
            return false;
        } catch (S3Exception exception){
            if(exception.statusCode() == 404 ) return false;
        }
        return false;
    }

}
