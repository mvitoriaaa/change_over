package com.foxconn.smtchangeover.audit;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Fornece o auditor atual para as anotações @CreatedBy e @LastModifiedBy.
 * Com User como principal no SecurityContext, auth.getName() retorna
 * User.getUsername() que é a matrícula do usuário.
 */
@Component
public class AuditorAwareImpl implements AuditorAware<String> {

    @Override
    public Optional<String> getCurrentAuditor() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.of("system");
        }

        // auth.getName() → User.getUsername() → matrícula do usuário logado
        return Optional.of(auth.getName());
    }
}
