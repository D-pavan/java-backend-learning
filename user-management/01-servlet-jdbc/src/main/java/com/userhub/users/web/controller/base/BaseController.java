package com.userhub.users.web.controller.base;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import com.userhub.users.exception.base.AppException;
import com.userhub.users.exception.request.MalformedRequestException;
import com.userhub.users.exception.request.RequestTooLargeException;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.security.context.SecurityContext;
import com.userhub.users.util.json.JsonUtil;
import com.userhub.users.web.error.ApiError;
import com.userhub.users.web.error.ExceptionMapper;
import com.userhub.users.web.response.JsonResponses;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public abstract class BaseController extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(BaseController.class);

    @Override
    protected final void service(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            switch (req.getMethod()) {
                case "GET" -> get(req, resp);
                case "POST" -> post(req, resp);
                case "PUT" -> put(req, resp);
                case "PATCH" -> patch(req, resp);
                case "DELETE" -> delete(req, resp);
                default -> methodNotAllowed(req, resp);
            }
        } catch (AppException e) {
            int status = ExceptionMapper.statusOf(e);
            log.debug("{} {} → {} {}", req.getMethod(), req.getRequestURI(), status, e.getCode());
            writeJson(resp, status, ExceptionMapper.toApiError(e, req.getRequestURI()));
        } catch (RuntimeException e) {
            log.error("Unhandled error on {} {}", req.getMethod(), req.getRequestURI(), e);
            writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, ExceptionMapper.internalError(req.getRequestURI()));
        }
    }

    protected void get(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        methodNotAllowed(req, resp);
    }

    protected void post(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        methodNotAllowed(req, resp);
    }

    protected void put(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        methodNotAllowed(req, resp);
    }

    protected void patch(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        methodNotAllowed(req, resp);
    }

    protected void delete(HttpServletRequest req, HttpServletResponse resp) throws AppException, IOException {
        methodNotAllowed(req, resp);
    }

    protected <T> T readJson(HttpServletRequest req, Class<T> type) throws MalformedRequestException, IOException {
        try {
            T body = JsonUtil.mapper().readValue(req.getInputStream(), type);
            if (body == null) {
                throw new MalformedRequestException("request body is required");
            }
            return body;
        } catch (UnrecognizedPropertyException e) {
            throw new MalformedRequestException("unknown field '" + e.getPropertyName() + "'");
        } catch (MismatchedInputException e) {
            String field = fieldPath(e);
            throw new MalformedRequestException(field.isEmpty()
                    ? "request body is required and must be a JSON object"
                    : "invalid value for '" + field + "'");
        } catch (JsonProcessingException e) {
            throw new MalformedRequestException("request body is not valid JSON");
        }
    }

    protected byte[] readBytes(HttpServletRequest req, int maxBytes) throws RequestTooLargeException, IOException {
        if (req.getContentLengthLong() > maxBytes) {
            throw new RequestTooLargeException(maxBytes);
        }
        byte[] data = req.getInputStream().readNBytes(maxBytes + 1);
        if (data.length > maxBytes) {
            throw new RequestTooLargeException(maxBytes);
        }
        return data;
    }

    protected void writeBytes(HttpServletResponse resp, String mediaType, byte[] data, int cacheSeconds) throws IOException {
        resp.setStatus(HttpServletResponse.SC_OK);
        resp.setContentType(mediaType);
        resp.setContentLength(data.length);
        resp.setHeader("Cache-Control", "private, max-age=" + cacheSeconds);
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("Content-Disposition", "inline");
        resp.getOutputStream().write(data);
    }

    protected void writeJson(HttpServletResponse resp, int status, Object body) throws IOException {
        JsonResponses.write(resp, status, body);
    }

    protected void created(HttpServletRequest req, HttpServletResponse resp, String path, Object body) throws IOException {
        resp.setHeader("Location", req.getContextPath() + path);
        writeJson(resp, HttpServletResponse.SC_CREATED, body);
    }

    protected void noContent(HttpServletResponse resp) {
        resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }

    protected CurrentUser currentUser() {
        return SecurityContext.get().orElse(null);
    }

    protected <E extends Enum<E>> E enumParam(HttpServletRequest req, String name, Class<E> type)
            throws MalformedRequestException {
        String value = req.getParameter(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        return Arrays.stream(type.getEnumConstants())
                .filter(constant -> constant.name().equalsIgnoreCase(value.strip()))
                .findFirst()
                .orElseThrow(() -> new MalformedRequestException("'" + name + "' must be one of "
                        + Arrays.toString(type.getEnumConstants())));
    }

    protected Boolean booleanParam(HttpServletRequest req, String name) throws MalformedRequestException {
        String value = req.getParameter(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        return switch (value.strip().toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new MalformedRequestException("'" + name + "' must be true or false");
        };
    }

    private void methodNotAllowed(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        writeJson(resp, HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                ExceptionMapper.methodNotAllowed(req.getMethod(), req.getRequestURI()));
    }

    private static String fieldPath(JsonMappingException e) {
        return e.getPath().stream()
                .map(JsonMappingException.Reference::getFieldName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("."));
    }
}
