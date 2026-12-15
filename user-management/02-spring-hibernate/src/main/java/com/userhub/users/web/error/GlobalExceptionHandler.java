package com.userhub.users.web.error;

import java.lang.reflect.Field;
import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.exception.avatar.InvalidAvatarException;
import com.userhub.users.exception.base.AppException;
import com.userhub.users.exception.request.MalformedRequestException;
import com.userhub.users.exception.request.RouteNotFoundException;
import com.userhub.users.exception.user.InvalidUserException;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;
import tools.jackson.databind.exc.UnrecognizedPropertyException;

/** Maps every exception to the ApiError JSON. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler
    ResponseEntity<ApiError> app(AppException e, HttpServletRequest req) {
        log.debug("{} {} -> {} {}", req.getMethod(), req.getRequestURI(), e.getStatus().value(), e.getCode());
        return ResponseEntity.status(e.getStatus()).body(ApiError.of(e, req.getRequestURI()));
    }

    // Messages follow the field order of the request record.
    @ExceptionHandler
    ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException e, HttpServletRequest req) {
        Object target = e.getBindingResult().getTarget();
        List<String> order = target == null ? List.of() : fieldNames(target.getClass());
        List<String> errors = e.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparingInt(error -> position(order, error.getField())))
                .map(FieldError::getDefaultMessage)
                .toList();
        return app(new InvalidUserException(errors), req);
    }

    // Entity validation right before Hibernate writes: still a 400, not a 500.
    @ExceptionHandler
    ResponseEntity<ApiError> invalidEntity(ConstraintViolationException e, HttpServletRequest req) {
        log.warn("Entity validation failed on {} {}: {}", req.getMethod(), req.getRequestURI(), e.getMessage());
        List<ConstraintViolation<?>> violations = List.copyOf(e.getConstraintViolations());
        Class<?> entity = violations.isEmpty() ? Object.class : violations.getFirst().getRootBeanClass();
        List<String> order = fieldNames(entity);
        List<String> errors = violations.stream()
                .sorted(Comparator.comparingInt(v -> position(order, v.getPropertyPath().toString())))
                .map(ConstraintViolation::getMessage)
                .toList();
        AppException mapped = entity.getPackageName().endsWith(".avatar")
                ? new InvalidAvatarException(errors)
                : new InvalidUserException(errors);
        return app(mapped, req);
    }

    @ExceptionHandler
    ResponseEntity<ApiError> commitFailed(TransactionSystemException e, HttpServletRequest req) {
        if (NestedExceptionUtils.getRootCause(e) instanceof ConstraintViolationException violation) {
            return invalidEntity(violation, req);
        }
        return unexpected(e, req);
    }

    // Fallback for @PreAuthorize without DeniedMessageHandler.
    @ExceptionHandler
    ResponseEntity<ApiError> authorizationDenied(AuthorizationDeniedException e, HttpServletRequest req) {
        return app(new AccessDeniedException("Access denied"), req);
    }

    // Optimistic lock failure, lock timeout or deadlock: nothing was written, client can retry.
    @ExceptionHandler
    ResponseEntity<ApiError> concurrentUpdate(ConcurrencyFailureException e, HttpServletRequest req) {
        log.info("Concurrent update on {} {}: {}", req.getMethod(), req.getRequestURI(), e.getMessage());
        return respond(HttpStatus.CONFLICT, "CONCURRENT_UPDATE",
                "The data was changed by another request at the same time; reload and try again", List.of(), req);
    }

    @ExceptionHandler
    ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException e, HttpServletRequest req) {
        String error = switch (e.getCause()) {
            case UnrecognizedPropertyException u -> "unknown field '" + u.getPropertyName() + "'";
            case MismatchedInputException m -> {
                String field = fieldPath(m);
                yield field.isEmpty()
                        ? "request body is required and must be a JSON object"
                        : "invalid value for '" + field + "'";
            }
            case JacksonException ignored -> "request body is not valid JSON";
            case null, default -> "request body is required";
        };
        return app(new MalformedRequestException(error), req);
    }

    @ExceptionHandler
    ResponseEntity<ApiError> noRoute(NoResourceFoundException e, HttpServletRequest req) {
        return app(new RouteNotFoundException(req.getRequestURI()), req);
    }

    // Bad id in the path is a 404; bad query parameter is a 400.
    @ExceptionHandler
    ResponseEntity<ApiError> badParameter(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        if (e.getParameter().hasParameterAnnotation(PathVariable.class)) {
            return app(new RouteNotFoundException(req.getRequestURI()), req);
        }
        Class<?> type = e.getRequiredType();
        String error;
        if (type != null && type.isEnum()) {
            error = "'" + e.getName() + "' must be one of " + Arrays.toString(type.getEnumConstants());
        } else if (type == Boolean.class || type == boolean.class) {
            error = "'" + e.getName() + "' must be true or false";
        } else {
            error = "invalid value for '" + e.getName() + "'";
        }
        return app(new MalformedRequestException(error), req);
    }

    @ExceptionHandler
    ResponseEntity<ApiError> methodNotAllowed(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        HttpStatus status = HttpStatus.METHOD_NOT_ALLOWED;
        Set<HttpMethod> allowed = Objects.requireNonNullElse(e.getSupportedHttpMethods(), Set.of());
        return ResponseEntity.status(status)
                .allow(allowed.toArray(HttpMethod[]::new))
                .body(apiError(status, "METHOD_NOT_ALLOWED", e.getMethod() + " is not supported here", List.of(), req));
    }

    @ExceptionHandler
    ResponseEntity<ApiError> unsupportedMediaType(HttpMediaTypeNotSupportedException e, HttpServletRequest req) {
        return respond(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                "Content-Type " + e.getContentType() + " is not supported here", List.of(), req);
    }

    @ExceptionHandler
    ResponseEntity<ApiError> unexpected(Exception e, HttpServletRequest req) {
        log.error("Unhandled error on {} {}", req.getMethod(), req.getRequestURI(), e);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Something went wrong; it has been logged", List.of(), req);
    }

    private static ResponseEntity<ApiError> respond(HttpStatus status, String code, String message,
                                                    List<String> errors, HttpServletRequest req) {
        return ResponseEntity.status(status).body(apiError(status, code, message, errors, req));
    }

    private static ApiError apiError(HttpStatus status, String code, String message, List<String> errors,
                                     HttpServletRequest req) {
        return new ApiError(status.value(), code, message, errors, req.getRequestURI(), Instant.now());
    }

    private static List<String> fieldNames(Class<?> type) {
        if (type.isRecord()) {
            return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
        }
        return Arrays.stream(type.getDeclaredFields()).map(Field::getName).toList();
    }

    // Unknown fields (e.g. class-level checks) go last.
    private static int position(List<String> order, String field) {
        int index = order.indexOf(field);
        return index < 0 ? Integer.MAX_VALUE : index;
    }

    private static String fieldPath(JacksonException e) {
        return e.getPath().stream()
                .map(JacksonException.Reference::getPropertyName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("."));
    }
}
