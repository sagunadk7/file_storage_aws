package com.sagun.file_storage_aws.scheduler;

import com.sagun.file_storage_aws.Service.AwsS3PresignedService;
import com.sagun.file_storage_aws.Service.UploadReconciliationService;
import com.sagun.file_storage_aws.entity.File;
import com.sagun.file_storage_aws.enums.UploadStatus;
import com.sagun.file_storage_aws.repository.FileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UploadCleanupScheduler {

    private final FileRepository fileRepository;
    private final AwsS3PresignedService awsS3PresignedService;
    private final UploadReconciliationService uploadReconciliationService;

    private static final Duration GRACE_PERIOD = Duration.ofMinutes(10);

    @Scheduled(cron = "0 0 2 * * *")
    public void cleanupExpiredUploads(){
        Instant cutOff = Instant.now()
                .minus(GRACE_PERIOD);

        List<UUID> fileIds = fileRepository.findExpiredPendingUploads(
                UploadStatus.PENDING,
                cutOff,
                PageRequest.of(0, 500)
        );

        log.info("Found {} expired pending uploads",fileIds.size());

        for(UUID fileId : fileIds){
            try {
                File file = fileRepository.findById(fileId)
                        .orElse(null);

                if(file == null){
                    continue;
                }
                boolean valid = awsS3PresignedService.verifyUploadObject(file);
                uploadReconciliationService.reconcile(fileId,valid);
            } catch (Exception e){
                log.error(
                        "Failed to reconcile upload: {}",
                        fileId,
                        e
                );
            }
        }
    }

}
