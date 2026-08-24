package com.foxconn.smtchangeover.utils;

import com.foxconn.smtchangeover.annotations.DomainEmail;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DomainEmailValidator implements ConstraintValidator<DomainEmail, String> {

    private String allowedDomain;

    @Override
    public void initialize(DomainEmail constraintAnnotation) {
        this.allowedDomain = constraintAnnotation.domain();
    }

    @Override
    public boolean isValid(String email, ConstraintValidatorContext context) {
        if (email == null || email.isEmpty()) {
            return true; // Let @Email handle null/empty validation
        }

        return email.toLowerCase().endsWith("@" + allowedDomain.toLowerCase());
    }
}
