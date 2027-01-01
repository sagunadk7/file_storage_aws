package com.sagun.file_storage_aws.repository;

import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.entity.Folder;
import com.sagun.file_storage_aws.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FolderRepository extends JpaRepository<Folder, UUID> {

    boolean existsByNameIgnoreCaseAndOwnerAndParentFolderIsNull(String folderName, User user);
    boolean existsByNameIgnoreCaseAndOwnerAndParentFolder(String name, User user, Folder parentFolder);

    @Query("SELECT f FROM Folder f WHERE f.folderId = :id AND f.owner.userId = :ownerId AND f.isTrashed = false")
    Optional<Folder> findByIdAndOwner(@Param("id") UUID id, @Param("ownerId") UUID ownerId);

    @Query("SELECT f FROM Folder f WHERE f.folderId = :id AND f.owner.userId = :ownerId")
    Optional<Folder> findByIdAndOwnerAll(@Param("id") UUID id, @Param("ownerId") UUID ownerId);

    List<Folder> findByAndParentFolderIsNullAndOwnerAndIsTrashedFalseOrderByNameAsc(User user);
    List<Folder> findByParentFolderAndOwnerAndIsTrashedFalseOrderByNameAsc(Folder parentFolder, User user);
    Optional<Folder> findByFolderIdAndOwnerUserIdAndIsTrashedFalse(UUID folderId, UUID ownerId);


}
