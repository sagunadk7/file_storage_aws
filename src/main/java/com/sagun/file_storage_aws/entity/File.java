package com.sagun.file_storage_aws.entity;

import com.sagun.file_storage_aws.enums.UploadStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;


import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "files", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"owner_id","folder_id","name"})
},
indexes = {
        @Index(name = "idx_files_folder", columnList = "folder_id")
})
public class File {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column( name = "file_id",updatable = false, nullable = false)
    private UUID fileId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id", nullable = false)
    private Folder folder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id",nullable = false)
    private User owner;

    @Column(nullable = false)
    private String name;

    @Column(name = "mime_type", nullable = false, length = 127)
    private String mimeType;

    @Column(name = "size_bytes",nullable = false)
    private Long sizeBytes;

    @Column(name = "s3_bucket",nullable = false)
    private String s3Bucket;

    @Column(name = "s3_key",nullable = false, unique = true, length = 1024)
    private String s3Key;

    @Column(name = "checksum_sha256",length = 64)
    private String checksumSha256;

    @Enumerated(EnumType.STRING)
    @Column(name = "upload_status",nullable = false, length = 20)
    private UploadStatus status = UploadStatus.PENDING;

    @Column(name = "is_trashed", nullable = false)
    private Boolean isTrashed = false;

    @Column(name = "trashed_at")
    private Instant trashedAt;

    @CreationTimestamp
    @Column(name = "created_at",nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at",nullable = false)
    private Instant updatedAt;

    @Column(name = "upload_expires_at")
    private Instant uploadExpiresAt;

    @Version
    private int version;
}
