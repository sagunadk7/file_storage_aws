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
import java.time.Instant;
import java.util.Locale;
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

    private static final Duration DOWNLOAD_EXPIRATION =
            Duration.ofMinutes(5);

    @Transactional
    public PresignedUploadResponseDto upload(UserPrincipal principal, FileRequestDto request) {

        UUID ownerId = getOwnerId(principal);
        if (request == null) {
            throw new IllegalArgumentException("Request is required");
        }

        UUID folderId = request.folderId();
        if (folderId == null) {
            throw new IllegalArgumentException("Provide destination folder");
        }

        String fileName = requireText(request.name(), "Provide file name");
        String mimeType = requireText(request.mimeType(), "Provide mimeType");


        Long fileSize = request.sizeBytes();
        if (fileSize == null || fileSize <= 0) {
            throw new IllegalArgumentException("Invalid size");
        }

        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new EntityNotFoundException("User does not exits"));

        long newUsed = owner.getStorageUsedBytes() + fileSize;
        Folder folder = folderRepository.findByIdAndOwner(folderId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Folder does not exists"));


        Optional<File> existing = fileRepository.findByNameIgnoreCaseAndOwnerUserIdAndFolderAndIsTrashedFalse(fileName, ownerId, folder);

        File file = existing.orElseGet(File::new);

        if (existing.isPresent() && file.getStatus() != UploadStatus.FAILED) {
            throw new DuplicateFileException("File with this name already exists in directory");
        }
        if (newUsed > owner.getStorageQuotaBytes()) {
            throw new QuotaExceededException(String.format(
                    "Storage quota exceeded: used %d of %d bytes, requested %d",
                    owner.getStorageUsedBytes(), owner.getStorageQuotaBytes(), fileSize
            )
            );
        }
        String key = buildS3Key(ownerId, folderId, fileName);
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
        return PresignedUploadResponseDto.from(saved, presignedPutObjectRequest);
    }

    @Transactional
    public ResponseEntity<Void> success(UserPrincipal principal, UUID fileId){
        UUID ownerId = getOwnerId(principal);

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
    public ResponseEntity<FileResponseDto>  downloadUrl(UserPrincipal principal, UUID folderId, UUID fileId ){
        UUID ownerId = principal.getId();

        File file = fileRepository.findByFileIdAndFolderFolderIdAndOwnerUserIdAndIsTrashedFalse(fileId, folderId, ownerId).orElseThrow(() -> new ResourceNotFoundException("File does not exits"));

        String s3Key = file.getS3Key();

        String downloadUrl = awsS3PresignedService.generateDownloadUrl(s3Key, DOWNLOAD_EXPIRATION).toString();
        return ResponseEntity.ok().body(FileResponseDto.from(file,downloadUrl,Instant.now().plus(DOWNLOAD_EXPIRATION)));
    }

    private UUID getOwnerId(UserPrincipal principal){
        if(principal == null || principal.getId() == null){
            throw new BadCredentialsException("Invalid Request");
        }

        return principal.getId();
    }
    private String requireText(String value, String message){
        if(value == null || value.isBlank()){
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private String buildS3Key(UUID ownerId, UUID folderId, String fileName) {
        String sanitized = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        return "users/" + ownerId + "/folders/" + folderId + "/" + UUID.randomUUID() + "-" + sanitized;
    }
    
    

}
