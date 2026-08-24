package com.foxconn.smtchangeover.model;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.time.ZoneId;

@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public abstract class PersistenceMetadata {

    private static final ZoneId MANAUS_ZONE = ZoneId.of("America/Manaus");

    @Hidden
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @Hidden
    @Column
    private LocalDateTime updatedAt;

    @Hidden
    @CreatedBy
    @Column(updatable = false)
    private String createdBy;

    @Hidden
    @LastModifiedBy
    @Column
    private String updatedBy;

    @PrePersist
    protected void onPrePersist() {
        LocalDateTime now = LocalDateTime.now(MANAUS_ZONE);
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        doOnPrePersist();
    }

    @PreUpdate
    protected void onPreUpdate() {
        updatedAt = LocalDateTime.now(MANAUS_ZONE);
        doOnPreUpdate();
    }

    protected void doOnPrePersist() {}
    protected void doOnPreUpdate() {}
}