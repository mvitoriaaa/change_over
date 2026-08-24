package com.foxconn.smtchangeover.exceptions.strategies;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

@Component
public class DataIntegrityViolationExceptionStrategy implements ExceptionHandlerStrategy {

    private static final List<Map.Entry<Predicate<String>, String>> RULES = List.of(
            // Unique constraints
            Map.entry(msg -> msg.contains("uc_flow_title"),
                    "A flow with this title already exists."),
            // NOT NULL — flow table
            Map.entry(msg -> msg.contains("'title'") && msg.contains("dbo.flow"),
                    "Flow title is required."),
            Map.entry(msg -> msg.contains("'enabled'") && msg.contains("dbo.flow"),
                    "Flow enabled status is required."),
            Map.entry(msg -> msg.contains("'sequential'") && msg.contains("dbo.flow"),
                    "Flow sequential flag is required."),
            Map.entry(msg -> msg.contains("'use_to'") && msg.contains("dbo.flow"),
                    "Flow use_to is required."),
            // NOT NULL — user_registration table
            Map.entry(msg -> msg.contains("'responsibility'") && msg.contains("dbo.user_registration"),
                    "Registration responsibility is required.")
    );

    @Override
    public boolean supports(Exception ex) {
        return ex instanceof DataIntegrityViolationException;
    }

    @Override
    public String handle(Exception ex) {
        for (Map.Entry<Predicate<String>, String> rule : RULES) {
            if (matchesAnyMessage(ex, rule.getKey())) {
                return rule.getValue();
            }
        }
        return "Invalid operation: data integrity violation.";
    }

    private boolean matchesAnyMessage(Throwable ex, Predicate<String> predicate) {
        Throwable current = ex;
        while (current != null) {
            if (current.getMessage() != null && predicate.test(current.getMessage())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
