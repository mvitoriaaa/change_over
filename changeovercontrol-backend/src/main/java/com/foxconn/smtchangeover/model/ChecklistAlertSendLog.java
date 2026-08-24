package com.foxconn.smtchangeover.model;

import com.foxconn.smtchangeover.enums.ChecklistAlertSendStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Log de envios de alertas via WhatsApp (WAHA) para itens de checklist em atraso.
 * Usado para monitoramento no dashboard de WAHA e controle de limite diário de envios.
 *
 * Nota: changelog Liquibase deve ser criado manualmente.
 */
@Entity
@Table(name = "checklist_alert_send_log")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class ChecklistAlertSendLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "checklist_operation_id", nullable = false)
    private Long checklistOperationId;

    @Column(name = "smt_line_name")
    private String smtLineName;

    @Column(name = "part_number")
    private String partNumber;

    @Column(name = "whatsapp_group_id")
    private String whatsappGroupId;

    @Column(name = "message", columnDefinition = "NVARCHAR(MAX)")
    private String message;

    @Column(name = "template_number")
    private Integer templateNumber;

    @Column(name = "delayed_item_numbers")
    private String delayedItemNumbers;

    @Column(name = "overall_delay_minutes")
    private Long overallDelayMinutes;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ChecklistAlertSendStatus status;

    @Column(name = "sent_at", columnDefinition = "DATETIME2")
    private LocalDateTime sentAt;

    @Column(name = "error_message", columnDefinition = "NVARCHAR(MAX)")
    private String errorMessage;

    @Column(name = "flow_id")
    private Long flowId;
}
