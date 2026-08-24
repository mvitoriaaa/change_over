package com.foxconn.smtchangeover.audit;

import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAccessor;
import java.util.Optional;

@Component("dateTimeProvider")
public class AuditingDateTimeProvider implements DateTimeProvider {

    @Override
    public Optional<TemporalAccessor> getNow() {

        return Optional.of(
                ZonedDateTime.ofInstant(Instant.now(), ZoneId.of("America/Manaus"))
                        .toLocalDateTime()
        );
    }
}