package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.config.S3PresignerConfig.AwsBucketName;
import com.sagun.file_storage_aws.dto.request.FileRequestDto;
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

import java.net.URL;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileService {

    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final FileRepository fileRepository;
    private final AwsBucketName awsBucketName;
    private final AwsS3PresignedService awsS3PresignedService;

    private static final Duration UPLOAD_EXPIRATION =
            Duration.ofMinutes(15);
    private static final Duration UPLOAD_GRACE_PERIOD =
            Duration.ofMinutes(10);
    private static final long MAX_STORAGE_QUOTA = 10L * 1024 * 1024 * 1024;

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

        String mimeType = request.mimeType() == null ? null : request.mimeType().trim();
        if (mimeType == null || mimeType.isEmpty()) {
            throw new IllegalArgumentException("Provide mimeType");
        }

        String fileName = request.name() == null ? null : request.name().trim();
        if (fileName == null || fileName.isEmpty()) {
            throw new IllegalArgumentException("Provide file name");
        }

        Long fileSize = request.sizeBytes();
        if(Objects.isNull(fileSize) || fileSize <= 0L){
            throw new IllegalArgumentException("Invalid size");
        }

        if(Objects.isNull(awsBucketName.name()) || awsBucketName.name().trim().isEmpty()){
            throw new IllegalArgumentException("No bucket name");
        }

        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new EntityNotFoundException("User does not exits"));
        long newUsed = owner.getStorageUsedBytes() + fileSize;
        if (newUsed > owner.getStorageQuotaBytes()) {
            throw new QuotaExceededException(String.format(
                    "Storage quota exceeded: used %d of %d bytes, requested %d",
                    owner.getStorageUsedBytes(), owner.getStorageQuotaBytes(), fileSize
            ));
        }
        Folder folder = folderRepository.findByIdAndOwner(folderId,ownerId)
                .orElseThrow(()-> new ResourceNotFoundException("Folder does not exists"));

        String key = buildS3Key(ownerId, folderId, fileName);

        Optional<File> existing = fileRepository.findByNameIgnoreCaseAndOwnerUserIdAndFolderAndIsTrashedFalse(fileName, ownerId,folder);
        if(existing.isPresent()){
            File file = existing.get();
            if(file.getStatus().equals(UploadStatus.FAILED)){
                file.setOwner(owner);
                file.setFolder(folder);
                file.setName(fileName);
                file.setMimeType(mimeType);
                file.setSizeBytes(fileSize);
                file.setS3Bucket(awsBucketName.name());
                file.setS3Key(key);
                file.setStatus(UploadStatus.PENDING);
                file.setUploadExpiresAt(Instant.now().plus(UPLOAD_EXPIRATION));
                owner.setStorageUsedBytes(newUsed);
                File saved = fileRepository.save(file);
                PresignedPutObjectRequest presignedPutObjectRequest = awsS3PresignedService.generateUploadUrl(key, fileSize, mimeType, Duration.ofMinutes(15));
                return PresignedUploadResponseDto.from(saved,presignedPutObjectRequest);
            } else {
                throw new DuplicateFileException("File with this name already exists in this directory");
            }
        }

        File file = new File();
        file.setOwner(owner);
        file.setFolder(folder);
        file.setName(fileName);
        file.setMimeType(mimeType);
        file.setSizeBytes(fileSize);
        file.setS3Bucket(awsBucketName.name());
        file.setS3Key(key);
        file.setStatus(UploadStatus.PENDING);
        file.setUploadExpiresAt(Instant.now().plus(UPLOAD_EXPIRATION));
        owner.setStorageUsedBytes(newUsed);

        File saved = fileRepository.save(file);
        PresignedPutObjectRequest presignedPutObjectRequest = awsS3PresignedService.generateUploadUrl(key, fileSize, mimeType, UPLOAD_EXPIRATION);
        return PresignedUploadResponseDto.from(saved,presignedPutObjectRequest);
    }

    @Transactional
    public ResponseEntity<Void> success(UserPrincipal principal, UUID fileId){
        UUID ownerId = principal.getId();
        if(ownerId == null){
            throw new BadCredentialsException("Invalid request");
        }
        File file = fileRepository.findByFileIdAndOwnerUserIdAndIsTrashedFalse(fileId,ownerId).orElseThrow(() -> new ResourceNotFoundException("File does not exists"));
        if (file.getStatus() != UploadStatus.PENDING) {
            throw new IllegalStateException("File is not in PENDING state");
        }

        if (!awsS3PresignedService.verifyUploadObject(file)) {
            return ResponseEntity.notFound().build();
        }

        file.setStatus(UploadStatus.ACTIVE);
        return ResponseEntity.ok().build();
    }

    @Transactional
    public ResponseEntity<Void> failed(UserPrincipal principal, UUID fileId){

        UUID ownerId = principal.getId();
        if(ownerId == null){
            throw new BadCredentialsException("Invalid request");
        }
        File file = fileRepository.findByFileIdAndOwnerUserIdAndIsTrashedFalse(fileId,ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("File does not exists"));

        if (file.getStatus() != UploadStatus.PENDING) {
            throw new IllegalStateException("File is not in PENDING state");
        }

        if(awsS3PresignedService.verifyUploadObject(file)){
            file.setStatus(UploadStatus.ACTIVE);
            return ResponseEntity.ok().build();
        }

        Instant failureTime = file.getUploadExpiresAt().plus(UPLOAD_GRACE_PERIOD);

        if(Instant.now().isBefore(failureTime)){
            return ResponseEntity.accepted().build();
        }

        file.setStatus(UploadStatus.FAILED);
        User owner = file.getOwner();

        owner.setStorageUsedBytes(
                owner.getStorageUsedBytes() - file.getSizeBytes()
        );
        return ResponseEntity.ok().build();
    }

    @Transactional
    public URL downloadUrl(){
        return awsS3PresignedService.generateDownloadUrl("users/e337eb06-caae-4fa7-ba8a-1f58fb47a5e4/folders/f7fa4216-73e6-4bc0-8d2a-faa989e40b3d/bbef861d-abfd-4212-985d-f81f5cc4e14c-photo-1498050108023-c5249f4df085.jpeg", Duration.ofDays(1)).url();

    }

    private String buildS3Key(UUID ownerId, UUID folderId, String fileName) {
        String sanitized = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return "users/" + ownerId + "/folders/" + folderId + "/" + UUID.randomUUID() + "-" + sanitized;
    }
    
    

}
