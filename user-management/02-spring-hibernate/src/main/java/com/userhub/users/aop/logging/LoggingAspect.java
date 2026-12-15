package com.userhub.users.aop.logging;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.core.annotation.Order;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.common.TemplateParserContext;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.userhub.users.config.properties.LoggingProperties;
import com.userhub.users.security.context.CurrentUser;

/**
 * Times every service call and writes {@link LogEvent} lines.
 * Order 0: must run after Spring's ExposeInvocationInterceptor, but outside @PreAuthorize and @Transactional,
 * so event lines are written only after the commit.
 */
@Aspect
@Component
@Order(LoggingAspect.ORDER)
public class LoggingAspect {

    static final int ORDER = 0;

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    private final ExpressionParser parser = new SpelExpressionParser();
    private final TemplateParserContext template = new TemplateParserContext();   // "#{" ... "}"
    private final ParameterNameDiscoverer parameterNames = new DefaultParameterNameDiscoverer();
    private final Map<String, Expression> parsed = new ConcurrentHashMap<>();
    private final long slowCallMillis;

    public LoggingAspect(LoggingProperties properties) {
        this.slowCallMillis = properties.slowCall().toMillis();
    }

    @Pointcut("execution(public * com.userhub.users.service..*(..))"
            + " || execution(public * com.userhub.users.security.userdetails..*(..))")
    void serviceMethods() {
    }

    @Around("serviceMethods()")
    public Object time(ProceedingJoinPoint call) throws Throwable {
        long start = System.nanoTime();
        String outcome = "ok";
        try {
            return call.proceed();
        } catch (Throwable e) {
            outcome = e.getClass().getSimpleName();
            throw e;
        } finally {
            long millis = Duration.ofNanos(System.nanoTime() - start).toMillis();
            Logger target = loggerOf(call);
            String method = call.getSignature().getDeclaringType().getSimpleName() + "." + call.getSignature().getName();
            if (millis >= slowCallMillis) {
                target.warn("Slow call: {} took {} ms ({})", method, millis, outcome);
            } else {
                target.debug("{} took {} ms ({})", method, millis, outcome);
            }
        }
    }

    @AfterReturning(pointcut = "@annotation(event)", returning = "result")
    public void logSuccess(JoinPoint call, LogEvent event, Object result) {
        write(call, event.level(), event.value(), result, null);
    }

    @AfterThrowing(pointcut = "@annotation(event)", throwing = "exception")
    public void logFailure(JoinPoint call, LogEvent event, Throwable exception) {
        if (!event.onError().isEmpty()) {
            write(call, event.level(), event.onError(), null, exception);
        }
    }

    private void write(JoinPoint call, Level level, String messageTemplate, Object result, Throwable exception) {
        Logger target = loggerOf(call);
        if (!target.isEnabledForLevel(level)) {
            return;
        }
        Method method = ((MethodSignature) call.getSignature()).getMethod();
        try {
            MethodBasedEvaluationContext context =
                    new MethodBasedEvaluationContext(call.getTarget(), method, call.getArgs(), parameterNames);
            context.setVariable("result", result);
            context.setVariable("exception", exception);
            context.setVariable("caller", caller());
            String message = parsed.computeIfAbsent(messageTemplate, t -> parser.parseExpression(t, template))
                    .getValue(context, String.class);
            target.atLevel(level).log(oneLine(message));
        } catch (RuntimeException e) {
            // a broken template must never break the request it logs
            log.warn("Could not write the log event of {}: {}", method.getName(), e.getMessage());
        }
    }

    private static Logger loggerOf(JoinPoint call) {
        return LoggerFactory.getLogger(call.getSignature().getDeclaringType());
    }

    private static CurrentUser caller() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof CurrentUser user ? user : null;
    }

    // Strip line breaks so a value can't fake a second log line.
    private static String oneLine(String message) {
        return message == null ? "" : message.replaceAll("[\\r\\n]", "_");
    }
}
