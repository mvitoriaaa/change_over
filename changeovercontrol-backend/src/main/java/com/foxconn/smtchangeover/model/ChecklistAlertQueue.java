package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.ChecklistAlertQueueStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Fila de alertas do ChecklistOperation. Cada entrada representa um alerta agendado
 * para ser disparado via WhatsApp quando itens do checklist entram em atraso.
 * Uma entrada PENDING por operação por vez — ao disparar, coleta todos os itens
 * atrasados naquele momento.
 *
 * Nota: changelog Liquibase deve ser criado manualmente.
 */
@Entity
@Table(name = "checklist_alert_queue")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class ChecklistAlertQueue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "checklist_operation_id", nullable = false)
    private Long checklistOperationId;

    /** Nível de escalada (1-based). Null = alerta sem hierarquia de níveis. */
    @Column(name = "level")
    private Integer level;

    /**
     * IDs dos ChecklistOperationResult atrasados no momento do disparo (CSV).
     * Null enquanto PENDING; preenchido antes de marcar SENT.
     * Usado para garantir que o mesmo item não reinicie um ciclo no mesmo nível.
     */
    @Column(name = "dispatched_result_ids", columnDefinition = "TEXT")
    private String dispatchedResultIds;

    @Column(name = "scheduled_send_at", nullable = false, columnDefinition = "DATETIME2")
    private LocalDateTime scheduledSendAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ChecklistAlertQueueStatus status;

    @Column(name = "created_at", nullable = false, columnDefinition = "DATETIME2")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now(ZoneId.of("America/Manaus"));
        }
        if (status == null) {
            status = ChecklistAlertQueueStatus.PENDING;
        }
    }
}
