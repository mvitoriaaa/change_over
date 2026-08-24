package com.foxconn.smtchangeover.utils;

import org.hibernate.PropertyNotFoundException;

import java.lang.reflect.Field;
import java.util.List;

public class ValidateFields {
    public static void validate(Object object, String... ignore) throws IllegalAccessException {
        for (Field field : object.getClass().getDeclaredFields()) {
            if (List.of(ignore).contains(field.getName())) {
                continue;
            }

            field.setAccessible(true);
            Object value = field.get(object);

            if (value == null) {
                throw new PropertyNotFoundException(
                        "The field '" + field.getName() + "' must not be null."
                );
            }

            if (value instanceof String && ((String) value).trim().isEmpty()) {
                throw new PropertyNotFoundException(
                        "The field '" + field.getName() + "' must not be empty."
                );
            }
        }
    }

    public static void validate(Object object) throws IllegalAccessException {
        validate(object, "");
    }

}
