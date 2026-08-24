package com.foxconn.smtchangeover.history.messageFormatter;

import com.foxconn.smtchangeover.model.UserRegistration;
import org.springframework.stereotype.Component;

@Component
public class UserRegistrationMessageFormatter implements HistoryMessageFormatter {

    @Override
    public boolean supports(Class<?> clazz) {
        return UserRegistration.class.isAssignableFrom(clazz);
    }

    @Override
    public String format(String propertyName, Object oldValue, Object newValue) {
        UserRegistration oldReg = (UserRegistration) oldValue;
        UserRegistration newReg = (UserRegistration) newValue;

        if (propertyName == null) {
            if (oldReg == null) {
                String regNumber = newReg != null && newReg.getUser() != null
                        ? newReg.getUser().getRegistrationNumber() : "-";
                return String.format("Usuário %s adicionado ao fluxo", regNumber);
            }
            if (newReg == null) {
                String regNumber = oldReg.getUser() != null
                        ? oldReg.getUser().getRegistrationNumber() : "-";
                return String.format("Usuário %s removido do fluxo", regNumber);
            }
            return "Membro do fluxo atualizado";
        }

        return switch (propertyName) {
            case "responsibility" -> String.format("Responsabilidade atualizada para '%s'",
                    newReg != null && newReg.getResponsibility() != null
                            ? newReg.getResponsibility().getDescription() : "-");
            case "position" -> String.format("Posição atualizada para %s",
                    newReg != null ? newReg.getPosition() : "-");
            case "delayMinutes" -> String.format("Tempo de espera atualizado para %s minuto(s)",
                    newReg != null ? newReg.getDelayMinutes() : "-");
            default -> "Membro do fluxo atualizado";
        };
    }
}
