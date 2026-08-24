package com.foxconn.smtchangeover.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;

@Entity
@Table(name = "v_unified_checklist_history")
@Immutable
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
public class ChecklistHistoryUnifiedView1 {
    @Id
    private String uniqueId;
    private Long revisionId;
    private LocalDateTime revisionDate;
    private Short revisionType;
    private String username;
    private String matricula;
    private String entityType;
    private Long entityId;
    private Long parentChecklistId;
}