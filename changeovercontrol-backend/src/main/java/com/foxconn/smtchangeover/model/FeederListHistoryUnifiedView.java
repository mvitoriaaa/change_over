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
 * Mapeamento JPA da view {@code v_unified_feeder_list_history}.
 * Une revisões de {@link FeederList} com a revisão mais antiga de {@link Bom} por partNumber,
 * permitindo paginação server-side no {@code FeederListHistoryService}.
 *
 * <p>A linha de {@code Bom} é processada como entrada sintética de ADD
 * (representando a origem da geração da Feeder List) e não expõe dados reais do BOM ao usuário.
 */
@Entity
@Table(name = "v_unified_feeder_list_history")
@Immutable
@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class FeederListHistoryUnifiedView {

    @Id
    private String uniqueId;

    private Long revisionId;
    private LocalDateTime revisionDate;
    private Short revisionType;
    private String username;
    private String matricula;

    /** "FeederList" | "Bom" — corresponde ao {@code entityClass.getSimpleName()} */
    private String entityType;

    private Long entityId;
    private String partNumber;
}