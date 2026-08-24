package com.foxconn.smtchangeover.event.listener;

import com.foxconn.smtchangeover.audit.AuditingDateTimeProvider;
import com.foxconn.smtchangeover.audit.BeanUtil;
import com.foxconn.smtchangeover.audit.CustomRevisionEntity;
import com.foxconn.smtchangeover.model.User;
import com.foxconn.smtchangeover.security.AuditContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.RevisionListener;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;

@Slf4j
public class CustomRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        CustomRevisionEntity customRevisionEntity = (CustomRevisionEntity) revisionEntity;

        AuditingDateTimeProvider dateTimeProvider = BeanUtil.getBean(AuditingDateTimeProvider.class);
        LocalDateTime now = (LocalDateTime) dateTimeProvider.getNow().orElse(LocalDateTime.now());
        customRevisionEntity.setTimestamp(now);

        // Prioridade 1: dados manuais do contexto (AuditContextHolder)
        String manualUsername = AuditContextHolder.getUserName();
        String manualRegister = AuditContextHolder.getRegister();



        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            setSystemUser(customRevisionEntity);
            return;
        }

        Object principal = authentication.getPrincipal();

        // Prioridade 2: User entity como principal (fluxo normal com JWT interno)
        if (principal instanceof User user) {
            setUserFromEntity(customRevisionEntity, user);
        } else {
            // Fallback: qualquer outro tipo de principal
            setUserFromAuthentication(customRevisionEntity, authentication, principal);
        }
    }

    private void setSystemUser(CustomRevisionEntity entity) {
        entity.setUsername("SYSTEM");
        entity.setRegister("SYSTEM");
        log.debug("Auditoria registrada para usuário: SYSTEM (sem autenticação)");
    }

    private void setUserFromEntity(CustomRevisionEntity entity, User user) {
        String matricula = user.getRegistrationNumber() != null ? user.getRegistrationNumber() : "UNKNOWN";

        // Tenta obter fullName do Employee (EAGER carregado na entidade User)
        String fullName = matricula;
        if (user.getEmployee() != null && user.getEmployee().getFullName() != null) {
            fullName = user.getEmployee().getFullName();
        }

        entity.setUsername(fullName);
        entity.setRegister(matricula);
        log.debug("Auditoria registrada para usuário: {} ({})", fullName, matricula);
    }

    private void setUserFromAuthentication(CustomRevisionEntity entity, Authentication authentication, Object principal) {
        String name = authentication.getName();
        entity.setUsername(name != null ? name : "UNKNOWN");
        entity.setRegister(name != null ? name : "UNKNOWN");
        log.warn("Principal não é User (tipo: {}). Usando fallback: {}",
                principal != null ? principal.getClass().getSimpleName() : "null", name);
    }

    private void setManualUser(CustomRevisionEntity entity, String username, String matricula) {
        entity.setUsername(username);
        entity.setRegister(matricula != null ? matricula : username);
        log.debug("Auditoria registrada via CONTEXTO MANUAL: {} ({})", username, matricula);
    }
}
