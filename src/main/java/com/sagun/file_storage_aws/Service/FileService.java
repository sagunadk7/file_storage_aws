package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.config.S3PresignerConfig.AwsBucketName;
import com.sagun.file_storage_aws.dto.request.FilePatchRequestDto;
import com.sagun.file_storage_aws.dto.request.FileRequestDto;
import com.sagun.file_storage_aws.dto.response.FilePatchResponseDto;
import com.sagun.file_storage_aws.dto.response.FileDownloadResponseDto;
import com.sagun.file_storage_aws.dto.response.PresignedUploadResponseDto;
import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.entity.Folder;
import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.enums.UploadStatus;
import com.sagun.file_storage_aws.exception.DuplicateFileException;
import com.sagun.file_storage_aws.exception.ForbiddenAccessException;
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
import java.util.*;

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

    @Transactional(readOnly = true)
    public ResponseEntity<FileDownloadResponseDto>  downloadUrl(UserPrincipal principal, UUID folderId, UUID fileId ){
        UUID ownerId = principal.getId();

        File file = fileRepository.findByFileIdAndFolderFolderIdAndOwnerUserIdAndIsTrashedFalse(fileId, folderId, ownerId).orElseThrow(() -> new ResourceNotFoundException("File does not exits"));

        String s3Key = file.getS3Key();

        String downloadUrl = awsS3PresignedService.generateDownloadUrl(s3Key, DOWNLOAD_EXPIRATION).toString();
        return ResponseEntity.ok().body(FileDownloadResponseDto.from(file,downloadUrl,Instant.now().plus(DOWNLOAD_EXPIRATION)));
    }

    @Transactional
    public Map<String, Object> patchFile(UserPrincipal principal, UUID fileId, FilePatchRequestDto request){
        UUID ownerId = getOwnerId(principal);
        File file = fileRepository.findByFileIdAndOwnerUserId(fileId, ownerId).orElseThrow(() -> new ResourceNotFoundException("File does not exists"));
        if(Boolean.TRUE.equals(file.getIsTrashed())){
            throw new ResourceNotFoundException("File does not exits");
        }
        boolean hasName = request.name() != null && !request.name().trim().isEmpty();
        boolean hasMove = request.movedToFolderId() != null;

        if(!hasMove && !hasName){
            throw new IllegalArgumentException("At least one of 'name' or 'movedToFolderId' must be provided");
        }
        Map<String, Object> filePatchResponse = new LinkedHashMap<>();
        List<String> messages = new ArrayList<>();

        boolean renameApplied = false;
        boolean moveApplied = false;

        User owner = userRepository.findById(ownerId).orElseThrow(() -> new EntityNotFoundException("User does not exists"));

        Folder destination = file.getFolder();
        boolean moveRequested = false;
        boolean moveRejected = false;

        if(hasMove){
            moveRequested = true;
            try {
                if(request.movedToFolderId().equals(file.getFolder().getFolderId())){
                    messages.add("Move failed: cannot move to the same folder");
                    moveRejected = true;
                } else {
                    Optional<Folder> target = folderRepository.findByIdAndOwner(
                            request.movedToFolderId(), ownerId
                    );
                    if(target.isEmpty()){
                        messages.add("Move failed: folder "+ request.movedToFolderId()+ " does not exists");
                    } else if (Boolean.TRUE.equals(target.get().getIsTrashed())) {
                        messages.add("Move failed: folder is in trash ");
                    } else {
                        destination = target.get();
                    }
                }
            } catch (Exception e){
                messages.add("Move failed: " + e.getMessage());
                moveRejected = true;
            }
        }

        if(hasName){
            try {
                boolean sameName = request.name().equals(file.getName());
                boolean exists = fileRepository.existsByNameIgnoreCaseAndOwnerAndFolder(request.name(), owner, destination);
                if(exists && !sameName){
                    messages.add("Rename failed: a file with this name already exits in the destination folder");
                } else {
                    file.setName(request.name());
                    renameApplied = !sameName;
                }
            } catch (Exception e){
                messages.add("Rename failed: "+ e.getMessage());
            }
        }

        if(moveRequested && !moveRejected){
            file.setFolder(destination);
            moveApplied =true;
        }

        filePatchResponse.put("success",messages.isEmpty());
        filePatchResponse.put("renameApplied",renameApplied);
        filePatchResponse.put("moveApplied", moveApplied);
        filePatchResponse.put("messages",messages);
        filePatchResponse.put("item",FilePatchResponseDto.from(file));

        return filePatchResponse;
    }

    @Transactional
    public ResponseEntity<Void> delete(UserPrincipal principal, UUID fileId){
        UUID ownerId = getOwnerId(principal);
        File file = fileRepository.findByFileIdAndOwnerUserIdAndIsTrashedFalse(fileId, ownerId).orElseThrow(() -> new ResourceNotFoundException("File does not exists"));
        if(!ownerId.equals(file.getOwner().getUserId())){
            throw new ForbiddenAccessException("Invalid Access");
        }
        User owner = loadOwner(ownerId);
        owner.setStorageUsedBytes(owner.getStorageUsedBytes() - file.getSizeBytes());
        file.setIsTrashed(true);
        file.setTrashedAt(Instant.now());
        return ResponseEntity.noContent().build();
    }

    @Transactional
    public ResponseEntity<Void> restore(UserPrincipal principal, UUID fileId){
        UUID ownerId = getOwnerId(principal);
        File file = fileRepository.findByFileIdAndOwnerUserId(fileId, ownerId).orElseThrow(() -> new ResourceNotFoundException("File does not exists"));
        if(!file.getIsTrashed().equals(Boolean.TRUE)){
            throw new IllegalStateException("File is already restored");
        }
        User owner = loadOwner(ownerId);
        owner.setStorageUsedBytes(owner.getStorageUsedBytes() + file.getSizeBytes());
        file.setIsTrashed(false);
        file.setTrashedAt(null);
        return ResponseEntity.ok().build();
    }
    
    @Transactional
    public ResponseEntity<Void> permanentDelete(UserPrincipal principal, UUID fileId){
        UUID ownerId = getOwnerId(principal);
        File file = fileRepository.findTrashFileByIdAndOwner(fileId, ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("File does not exists"));
        if(awsS3PresignedService.verifyUploadObject(file)){
            awsS3PresignedService.deleteUploadObject(file);
            User owner = loadOwner(ownerId);
            owner.setStorageUsedBytes(owner.getStorageUsedBytes() - file.getSizeBytes());
            fileRepository.delete(file);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    private User loadOwner(UUID userId){
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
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
