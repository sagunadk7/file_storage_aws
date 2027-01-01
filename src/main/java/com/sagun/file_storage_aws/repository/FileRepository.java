package com.sagun.file_storage_aws.repository;

import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.entity.Folder;
import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.enums.UploadStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FileRepository extends JpaRepository<File, UUID> {

    List<File> findByFolderAndOwnerAndIsTrashedFalseOrderByCreatedAtDesc(Folder folder, User owner );

    boolean existsByNameIgnoreCaseAndOwnerAndFolder(String name,User owner, Folder folder);
    Optional<File> findByFileIdAndOwnerUserIdAndIsTrashedFalse(UUID fileId, UUID ownerId);
    Optional<File> findByNameIgnoreCaseAndOwnerUserIdAndFolderAndIsTrashedFalse(String name, UUID ownerId, Folder folder);
    Optional<File> findByFileIdAndOwnerUserId(UUID fileId, UUID ownerId);
    @Query("""
    SELECT f.fileId
    FROM File f
    WHERE f.status = :status
    AND f.uploadExpiresAt <= :cutoff
    AND f.isTrashed = false
    ORDER BY f.uploadExpiresAt ASC
""")
    List<UUID> findExpiredPendingUploads(
            @Param("status") UploadStatus status,
            @Param("cutoff") Instant cutoff,
            Pageable pageable
    );

    @Query("SELECT f FROM File f WHERE f.fileId = :id AND f.owner.userId = :ownerId AND f.isTrashed = true")
    Optional<File> findTrashFileByIdAndOwner(@Param("id") UUID id, @Param("ownerId") UUID ownerId);

    Optional<File> findByFileIdAndFolderFolderIdAndOwnerUserIdAndIsTrashedFalse(UUID fileId, UUID folderId, UUID ownerId);



}
