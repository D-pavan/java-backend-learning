package com.userhub.users.security.access;

import org.aopalliance.intercept.MethodInvocation;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.authorization.method.MethodAuthorizationDeniedHandler;
import org.springframework.stereotype.Component;

import com.userhub.users.exception.auth.AccessDeniedException;

/** Turns a failed @PreAuthorize into ACCESS_DENIED with the method's @DeniedMessage. */
@Component
public class DeniedMessageHandler implements MethodAuthorizationDeniedHandler {

    static final String DEFAULT_MESSAGE = "Access denied";

    @Override
    public Object handleDeniedInvocation(MethodInvocation invocation, AuthorizationResult result) {
        DeniedMessage message = invocation.getMethod().getAnnotation(DeniedMessage.class);
        throw new AccessDeniedException(message != null ? message.value() : DEFAULT_MESSAGE);
    }
}
