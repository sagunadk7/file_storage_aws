package com.sagun.file_storage_aws.repository;

import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.entity.Folder;
import com.sagun.file_storage_aws.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.awt.print.Pageable;
import java.util.List;
import java.util.UUID;

@Repository
public interface FileRepository extends JpaRepository<File, UUID> {

    List<File> findByFolderAndOwnerAndIsTrashedFalseOrderByCreatedAtDesc(Folder folder, User owner );

    boolean existsByNameIgnoreCaseAndOwnerAndFolder(User owner, Folder folder, String name);

}
