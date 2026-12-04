package com.codingshuttle.distributed_lovable.workspace_service.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Setter
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "projects",
    indexes = {
//        @Index(name = "idx_projects_updates_at_desc", columnList = "updated_at DESC, deleted_at"),
        @Index(name = "idx_project_deleted_at", columnList = "deleted_at")
    }
)
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false)
    String name;

    @Builder.Default
    @Column(nullable = false)
    Boolean isPublic = false;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    Instant createdAt;

    @UpdateTimestamp
    @Column
    Instant updatedAt;

    @Column
    Instant deletedAt;

}
