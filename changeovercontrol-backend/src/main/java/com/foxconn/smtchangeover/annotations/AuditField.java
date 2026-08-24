package com.foxconn.smtchangeover.annotations;

import com.foxconn.smtchangeover.enums.AuditFieldType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditField {
    AuditFieldType value();
}