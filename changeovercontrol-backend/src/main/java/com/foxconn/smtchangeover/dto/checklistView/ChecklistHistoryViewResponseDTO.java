package com.foxconn.smtchangeover.dto.checklistView;

import com.foxconn.smtchangeover.enums.ChecklistAprovStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ChecklistHistoryViewResponseDTO {

    private String partNumber;
    private String lineSmt;
    private String type;
    private LocalTime totalTime;
    private Long version;
    private LocalDateTime registrationDate;
    private ChecklistAprovStatus status;
    private List<HistoryItemDTO> history;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class HistoryItemDTO {
        private String event; // Alterado de "description" para "event"
        private String eventType;
        private String user;
        private String matricula;
        private LocalDateTime timestamp;
        private Long version;

        // Método para formatar conforme especificação
        public String getFormattedDescription() {
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yy");
            DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

            return String.format("Usuário: %s. Data criada: %s. Hora Criada: %s.",
                    user,
                    timestamp.toLocalDate().format(dateFormatter),
                    timestamp.toLocalTime().format(timeFormatter)
            );
        }
    }
}

