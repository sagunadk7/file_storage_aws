package com.sagun.file_storage_aws.entity;

import com.sagun.file_storage_aws.enums.AccessRole;
import com.sagun.file_storage_aws.enums.ResourceType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Table(name = "permissions",
uniqueConstraints = {
        @UniqueConstraint(name = "permission_resource_id_shared_with_user_id_key", columnNames = {"resource_id","shared_with_user_id"})
},
indexes = @Index(name = "idx_permissions_user",columnList = "shared_with_user_id"))
public class Permission {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "permission_id", nullable = false,updatable = false)
    private UUID permissionId;

    @Column(name = "resource_id",nullable = false)
    private UUID resourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "resource_type",nullable = false, length = 10)
    private ResourceType resourceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shared_with_user_id",nullable = false)
    private User sharedWithUser;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AccessRole accessRole = AccessRole.VIEWER;

    @CreationTimestamp
    @Column(name = "created_at",nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private Long version;

}
