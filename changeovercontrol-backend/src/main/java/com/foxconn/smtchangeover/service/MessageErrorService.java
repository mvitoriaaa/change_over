package com.foxconn.smtchangeover.service;

import com.foxconn.smtchangeover.dto.UserDTO;
import com.foxconn.smtchangeover.exceptions.ExceptionMessageCodes;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class MessageErrorService {
    private final UserService userService;
    private final MessageSource messageSource;
    private static final Locale DEFAULT_LOCALE = Locale.of("pt", "BR");

    public String getErrorMessage(Class<? extends Throwable> exceptionClass, Object... args) {
        String code = ExceptionMessageCodes.resolve(exceptionClass);
        Locale locale = resolveLocale();

        try {
            return messageSource.getMessage(code, args, locale);
        } catch (NoSuchMessageException e) {
            return code;
        }
    }

    private Locale resolveLocale() {
        try {
            UserDTO.Response currentUser = this.userService.findSelfUser();
            String lang = currentUser.getDefaultLanguage();
            return lang == null ? DEFAULT_LOCALE : Locale.forLanguageTag(lang);
        } catch (Exception e) {
            log.warn("error");
            return DEFAULT_LOCALE;
        }
    }
}