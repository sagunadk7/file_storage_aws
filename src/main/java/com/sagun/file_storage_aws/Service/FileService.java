package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.config.S3PresignerConfig.AwsBucketName;
import com.sagun.file_storage_aws.dto.request.FileRequestDto;
import com.sagun.file_storage_aws.dto.response.FileResponseDto;
import com.sagun.file_storage_aws.dto.response.PresignedUploadResponseDto;
import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.entity.Folder;
import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.enums.UploadStatus;
import com.sagun.file_storage_aws.exception.DuplicateFileException;
import com.sagun.file_storage_aws.exception.QuotaExceededException;
import com.sagun.file_storage_aws.exception.ResourceNotFoundException;
import com.sagun.file_storage_aws.principal.UserPrincipal;
import com.sagun.file_storage_aws.repository.FileRepository;
import com.sagun.file_storage_aws.repository.FolderRepository;
import com.sagun.file_storage_aws.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileService {

    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final FileRepository fileRepository;
    private final AwsBucketName awsBucketName;
    private final AwsS3PresignedService awsS3PresignedService;

    @Transactional
    public PresignedUploadResponseDto upload(UserPrincipal principal, FileRequestDto request){

        UUID ownerId = principal.getId();
        if(Objects.isNull(ownerId)){
            throw new BadCredentialsException("Invalid request");
        }

        UUID folderId = request.folderId();
        if(Objects.isNull(folderId) || folderId.toString().trim().isEmpty()){
            throw new IllegalArgumentException("Provide destination folder");
        }

        String mimeType = request.mimeType();
        if(Objects.isNull(mimeType) || mimeType.trim().isEmpty()){
            throw new IllegalArgumentException("Provide mimeType");
        }
        mimeType = request.mimeType();

        String fileName = request.name();
        if(Objects.isNull(fileName) || fileName.trim().isEmpty()){
            throw new IllegalArgumentException("Provide file name");
        }
        fileName = request.name().trim();

        Long fileSize = request.sizeBytes();
        if(Objects.isNull(fileSize) || fileSize <= 0L){
            throw new IllegalArgumentException("Invalid size");
        }

        if(Objects.isNull(awsBucketName.name()) || awsBucketName.name().trim().isEmpty()){
            throw new IllegalArgumentException("No bucket name");
        }

        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new EntityNotFoundException("User does not exits"));
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(()-> new ResourceNotFoundException("Folder does not exists"));
        boolean exists = fileRepository.existsByNameIgnoreCaseAndOwnerAndFolder(fileName,owner,folder);
        if(exists){
            throw new DuplicateFileException("File with this name already exists in this directory");
        }
        long newUsed = owner.getStorageUsedBytes() + fileSize;
        if (newUsed > owner.getStorageQuotaBytes()) {
            throw new QuotaExceededException(String.format(
                    "Storage quota exceeded: used %d of %d bytes, requested %d",
                    owner.getStorageUsedBytes(), owner.getStorageQuotaBytes(), fileSize
            ));
        }
        String key = buildS3Key(ownerId, folderId, fileName);

        File file = new File();
        file.setOwner(owner);
        file.setFolder(folder);
        file.setName(fileName);
        file.setMimeType(mimeType);
        file.setSizeBytes(fileSize);
        file.setS3Bucket(awsBucketName.name());
        file.setS3Key(key);
        file.setStatus(UploadStatus.PENDING);

        owner.setStorageUsedBytes(newUsed);

        File saved = fileRepository.save(file);
        PresignedPutObjectRequest presignedPutObjectRequest = awsS3PresignedService.generateUploadUrl(key, mimeType, Duration.ofMinutes(15));
        return PresignedUploadResponseDto.from(saved,presignedPutObjectRequest);
    }
    
    public ResponseEntity<Void> updateStatus(UserPrincipal principal, UUID fileId){
        UUID ownerId = principal.getId();
        if(Objects.isNull(ownerId)){
            throw new BadCredentialsException("Invalid request");
        }
        File file = fileRepository.findById(fileId).orElseThrow(() -> new ResourceNotFoundException("File does not exists"));
        String s3Key = file.getS3Key().trim();
        boolean exists = awsS3PresignedService.objectExists(s3Key);
        if(!exists){
           return ResponseEntity.notFound().build();
        }
        file.setStatus(UploadStatus.ACTIVE);
        fileRepository.save(file);
        return ResponseEntity.ok().build();
    }
    
    private String buildS3Key(UUID ownerId, UUID folderId, String fileName) {
        String sanitized = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return "users/" + ownerId + "/folders/" + folderId + "/" + UUID.randomUUID() + "-" + sanitized;
    }
    
    

}
