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
 * Mapeamento JPA da view {@code v_unified_wf_history}.
 * Une revisões de {@link Wf}, {@link WorkOrder} e {@link FeederList} por partNumber / woSapNumber,
 * permitindo paginação server-side no {@code WfHistoryService}.
 */
@Entity
@Table(name = "v_unified_wf_history")
@Immutable
@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class WfHistoryUnifiedView {

    @Id
    private String uniqueId;

    private Long revisionId;
    private LocalDateTime revisionDate;
    private Short revisionType;
    private String username;
    private String matricula;

    /** "Wf" | "WorkOrder" | "FeederList" — corresponde ao {@code entityClass.getSimpleName()} */
    private String entityType;

    private Long entityId;
    private String partNumber;
    private String woSapNumber;
}