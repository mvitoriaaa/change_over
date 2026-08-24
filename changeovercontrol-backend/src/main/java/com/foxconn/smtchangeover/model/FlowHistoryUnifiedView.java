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

/**
 * Mapeamento JPA da view {@code v_unified_flow_history}.
 * Une revisões de {@link Flow}, {@link UserRegistration} e {@link AbsenceSign} por flowId,
 * permitindo paginação server-side no {@code FlowHistoryService}.
 */
@Entity
@Table(name = "v_unified_flow_history")
@Immutable
@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FlowHistoryUnifiedView {

    @Id
    private String uniqueId;

    private Long revisionId;
    private LocalDateTime revisionDate;
    private Short revisionType;
    private String username;
    private String matricula;

    /** "Flow" | "UserRegistration" | "AbsenceSign" — corresponde ao {@code entityClass.getSimpleName()} */
    private String entityType;

    private Long entityId;
    private Long flowId;
}