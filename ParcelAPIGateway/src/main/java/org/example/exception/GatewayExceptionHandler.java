package org.example.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.example.web.RequestIdFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Instant;

/**
 * A gateway hibakezelője. A backendtől érkező 4xx/5xx válaszok NEM ide futnak be:
 * azokat a DataService változtatás nélkül továbbítja. Itt csak a gateway saját
 * hibái (backend nem elérhető, időtúllépés, túl nagy kérés, ismeretlen útvonal)
 * kapnak egységes, belső részletet nem tartalmazó választ.
 */
@Slf4j
@RestControllerAdvice
public class GatewayExceptionHandler {

    @ExceptionHandler(GatewayException.class)
    public ResponseEntity<GatewayErrorResponse> handleGateway(GatewayException ex, HttpServletRequest request) {
        return respond(ex.getStatus(), ex.getErrorCode(), ex.getMessage(), request);
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<GatewayErrorResponse> handleBackendAccess(ResourceAccessException ex,
                                                                    HttpServletRequest request) {
        if (isTimeout(ex)) {
            log.warn("A backend nem válaszolt időben: {} {}", request.getMethod(), request.getRequestURI());
            return respond(HttpStatus.GATEWAY_TIMEOUT, GatewayErrorCode.BACKEND_TIMEOUT,
                    "A szolgáltatás nem válaszolt időben. Próbáld újra később.", request);
        }
        log.error("A backend nem érhető el: {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.BAD_GATEWAY, GatewayErrorCode.BACKEND_UNAVAILABLE,
                "A szolgáltatás átmenetileg nem érhető el. Próbáld újra később.", request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<GatewayErrorResponse> handleNotFound(NoResourceFoundException ex,
                                                               HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, GatewayErrorCode.RESOURCE_NOT_FOUND,
                "A kért útvonal nem létezik.", request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<GatewayErrorResponse> handleMethod(HttpRequestMethodNotSupportedException ex,
                                                             HttpServletRequest request) {
        return respond(HttpStatus.METHOD_NOT_ALLOWED, GatewayErrorCode.METHOD_NOT_ALLOWED,
                "A(z) " + ex.getMethod() + " metódus nem támogatott.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<GatewayErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Váratlan gateway hiba: {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, GatewayErrorCode.INTERNAL_ERROR,
                "Váratlan hiba történt. Ha a hiba ismétlődik, jelezd a kérésazonosítóval együtt.", request);
    }

    private static boolean isTimeout(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException) {
                return true;
            }
        }
        return false;
    }

    private static ResponseEntity<GatewayErrorResponse> respond(HttpStatus status, GatewayErrorCode code,
                                                                String message, HttpServletRequest request) {
        GatewayErrorResponse body = new GatewayErrorResponse(status.value(), code.getCode(), message,
                Instant.now(), request.getRequestURI(), RequestIdFilter.currentRequestId());
        return ResponseEntity.status(status).body(body);
    }
}
