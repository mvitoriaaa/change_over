package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.AbsenceSign;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;

@Component
public class AbsenceSignMessageFormatter implements HistoryMessageFormatter {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    public boolean supports(Class<?> clazz) {
        return AbsenceSign.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(String propertyName, Object oldValue, Object newValue) {
        AbsenceSign oldAbs = (AbsenceSign) oldValue;
        AbsenceSign newAbs = (AbsenceSign) newValue;

        if (propertyName == null) {
            if (oldAbs == null) {
                String tempRegNumber = "-";
                if (newAbs != null
                        && newAbs.getTemporaryRegistrations() != null
                        && !newAbs.getTemporaryRegistrations().isEmpty()
                        && newAbs.getTemporaryRegistrations().get(0).getUser() != null) {
                    tempRegNumber = newAbs.getTemporaryRegistrations().get(0).getUser().getRegistrationNumber();
                }
                String start = newAbs != null && newAbs.getStartDate() != null
                        ? newAbs.getStartDate().format(DATE_FMT) : "-";
                String end = newAbs != null && newAbs.getEndDate() != null
                        ? newAbs.getEndDate().format(DATE_FMT) : "-";
                return String.format("Usuário %s temporário informado de %s até %s", tempRegNumber, start, end);
            }
            if (newAbs == null) {
                return "Ausência removida";
            }
            return "Ausência atualizada";
        }

        return switch (propertyName) {
            case "startDate" -> String.format("Data início da ausência atualizada para %s",
                    newAbs != null && newAbs.getStartDate() != null
                            ? newAbs.getStartDate().format(DATE_FMT) : "-");
            case "endDate" -> String.format("Data fim da ausência atualizada para %s",
                    newAbs != null && newAbs.getEndDate() != null
                            ? newAbs.getEndDate().format(DATE_FMT) : "-");
            default -> "Ausência atualizada";
        };
    }
}
