package com.foxconn.smtchangeover.audit;

import com.foxconn.smtchangeover.annotations.AuditField;
import com.foxconn.smtchangeover.enums.AuditFieldType;
import com.foxconn.smtchangeover.security.AuditContextHolder;
import com.foxconn.smtchangeover.service.AuthService;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;

@Aspect
@Component
@Slf4j
public class AuditManualUserAspect {

    @Before("@annotation(com.foxconn.smtchangeover.annotations.AuditManualUser)")
    public void handleManualAudit(JoinPoint joinPoint) {
        // 1. Verifica se o usuário é anônimo (ajuste o caminho se necessário)
        if (!AuthService.isAnonymous()) {
            return;
        }

        // 2. Procura nos argumentos do método pelo campo anotado
        for (Object arg : joinPoint.getArgs()) {
            if (arg == null) continue;

            String identifier = findIdentifier(arg);
            if (identifier != null) {
                // Seta o MESMO valor para os dois campos no Contexto
                AuditContextHolder.setUserName(identifier, identifier);
                log.info("AOP: Auditoria configurada para o identificador: {}", identifier);
                break;
            }
        }
    }

    private String findIdentifier(Object dto) {
        try {
            for (Field field : dto.getClass().getDeclaredFields()) {
                AuditField annot = field.getAnnotation(AuditField.class);
                if (annot != null && annot.value() == AuditFieldType.IDENTIFIER) {
                    field.setAccessible(true);
                    return (String) field.get(dto);
                }
            }
        } catch (Exception e) {
            log.error("AOP: Erro ao ler campo do DTO", e);
        }
        return null;
    }
}