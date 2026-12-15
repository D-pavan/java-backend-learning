package com.userhub.users.aop.logging;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.slf4j.event.Level;

/**
 * Log line written after the method returns. SpEL template: method args by name, #result, #exception, #caller.
 * Only what the template names is logged.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogEvent {

    String value();

    /** Written when the method throws; empty means nothing. */
    String onError() default "";

    Level level() default Level.INFO;
}
