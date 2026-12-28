package com.sagun.file_storage_aws.Service;

import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.entity.User;
import com.sagun.file_storage_aws.enums.UploadStatus;
import com.sagun.file_storage_aws.repository.FileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UploadReconciliationService {

    private final FileRepository fileRepository;

    @Transactional
    public void reconcile(UUID fileId, boolean objectValid){
        File file = fileRepository.findById(fileId)
                .orElse(null);

        if(file == null || file.getStatus() != UploadStatus.PENDING){
            return;
        }

        if(objectValid){
            file.setStatus(UploadStatus.ACTIVE);
            return;
        }

        User owner = file.getOwner();
        owner.setStorageUsedBytes(owner.getStorageQuotaBytes() - file.getSizeBytes());
        fileRepository.delete(file);
    }

}
