package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.NotificationCleanupStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Log de execuções da rotina de retenção de notificações
 * ({@code NotificationCleanupService}). Uma linha por execução, com a
 * quantidade removida e o status (sucesso/falha) para rastreabilidade.
 */
@Entity
@Table(name = "notification_cleanup_log")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class NotificationCleanupLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;

    @Column(name = "cutoff_date", nullable = false)
    private LocalDateTime cutoffDate;

    @Column(name = "retention_days", nullable = false)
    private Integer retentionDays;

    @Column(name = "batch_size", nullable = false)
    private Integer batchSize;

    @Column(name = "removed_count", nullable = false)
    private Integer removedCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private NotificationCleanupStatus status;

    @Column(name = "error_message", columnDefinition = "NVARCHAR(MAX)")
    private String errorMessage;
}
