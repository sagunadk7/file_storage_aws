package com.sagun.file_storage_aws.repository;

import com.sagun.file_storage_aws.entity.Folder;
import com.sagun.file_storage_aws.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface FolderRepository extends JpaRepository<Folder, UUID> {

    boolean existsByNameAndOwnerAndParentFolderIsNull(String folderName, User user);
    boolean existsByNameAndOwnerAndParentFolder(String name, User user, Folder parentFolder);

    @Query("SELECT f FROM Folder f WHERE f.folderId = :id AND f.owner.userId = :ownerId")
    Optional<Folder> findByIdAndOwner(@Param("id") UUID id, @Param("ownerId") UUID ownerId);
}
