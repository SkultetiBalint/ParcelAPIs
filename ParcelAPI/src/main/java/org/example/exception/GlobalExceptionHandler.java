package org.example.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.example.models.dto.ErrorResponseDTO;
import org.example.models.enums.OwnStatusCodeEnum;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Globális hibakezelő. Egységes {@link ErrorResponseDTO} választ ad vissza minden Spring MVC
 * hibára, hogy a frontend jól strukturált, magyar nyelvű üzeneteket tudjon megjeleníteni.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        log.warn("NotFoundException: {}", ex.getMessage());
        return build(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), request, null);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadRequest(BadRequestException ex, HttpServletRequest request) {
        log.warn("BadRequestException: {}", ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, ex.getErrorCode(), ex.getMessage(), request, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleValidation(MethodArgumentNotValidException ex,
                                                             HttpServletRequest request) {
        List<ErrorResponseDTO.FieldErrorDTO> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();

        String message = fieldErrors.isEmpty()
                ? "Érvénytelen kérés"
                : "Érvénytelen mezők: " + fieldErrors.size();

        log.warn("Validation failed: {} field error(s)", fieldErrors.size());
        return build(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.VALIDATION_ERROR, message, request, fieldErrors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleConstraintViolation(ConstraintViolationException ex,
                                                                      HttpServletRequest request) {
        List<ErrorResponseDTO.FieldErrorDTO> fieldErrors = ex.getConstraintViolations().stream()
                .map(this::toFieldError)
                .toList();

        return build(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.VALIDATION_ERROR,
                "Érvénytelen paraméterek", request, fieldErrors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotReadable(HttpMessageNotReadableException ex,
                                                              HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.BAD_REQUEST,
                "Hibás vagy értelmezhetetlen kérés-test", request, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponseDTO> handleMissingParam(MissingServletRequestParameterException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.BAD_REQUEST,
                "Hiányzó paraméter: " + ex.getParameterName(), request, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDTO> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                               HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.BAD_REQUEST,
                "Érvénytelen érték a(z) '" + ex.getName() + "' paraméterhez", request, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                                     HttpServletRequest request) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, OwnStatusCodeEnum.BAD_REQUEST,
                "A HTTP metódus nem támogatott: " + ex.getMethod(), request, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseDTO> handleAuth(AuthenticationException ex, HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, OwnStatusCodeEnum.BAD_REQUEST,
                "Hitelesítés sikertelen", request, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, OwnStatusCodeEnum.BAD_REQUEST,
                "Nincs jogosultság a művelethez", request, null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponseDTO> handleResponseStatus(ResponseStatusException ex, HttpServletRequest request) {
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        OwnStatusCodeEnum code = status.is4xxClientError()
                ? OwnStatusCodeEnum.BAD_REQUEST
                : OwnStatusCodeEnum.INTERNAL_ERROR;
        String message = ex.getReason() != null ? ex.getReason() : status.getReasonPhrase();
        return build(status, code, message, request, null);
    }

    /**
     * Hibás kliens-adatok pl. nem megfelelő enum érték, üres argumentum a service-ben.
     * Ezek 500 helyett 400-ként térnek vissza, mert a kliens hibája.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDTO> handleIllegalArgument(IllegalArgumentException ex,
                                                                  HttpServletRequest request) {
        log.warn("IllegalArgumentException: {}", ex.getMessage());
        return build(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.BAD_REQUEST,
                ex.getMessage() != null ? ex.getMessage() : "Érvénytelen argumentum", request, null);
    }

    /**
     * Adatbázis-szintű constraint sértés (UNIQUE, FK, NOT NULL).
     * Ez kliens-adathiba, ezért 400-as válasz a megfelelő.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataIntegrity(DataIntegrityViolationException ex,
                                                                HttpServletRequest request) {
        log.warn("DataIntegrityViolationException: {}", ex.getMostSpecificCause().getMessage());
        String detail = ex.getMostSpecificCause().getMessage();
        String userMessage = "Adatbázis-megszorítást sért a kérés";
        if (detail != null) {
            String lower = detail.toLowerCase();
            if (lower.contains("unique") || lower.contains("duplicate")) {
                userMessage = "Ilyen rekord már létezik a rendszerben";
            } else if (lower.contains("foreign key")) {
                userMessage = "Hivatkozott rekord nem található";
            } else if (lower.contains("not null") || lower.contains("null value")) {
                userMessage = "Kötelező mező hiányzik";
            }
        }
        return build(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.BAD_REQUEST, userMessage, request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleOther(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error on path={} : {}", request.getRequestURI(), ex.getMessage(), ex);

        // A tényleges hiba osztálya és üzenete is visszamegy a kliensnek, hogy a frontenden
        // ne csak "Váratlan szerverhiba" jelenjen meg, hanem konkrét, debugolható információ.
        // (Ez development-friendly; production-ban ezt érdemes szűkíteni.)
        String detail = ex.getClass().getSimpleName();
        if (ex.getMessage() != null && !ex.getMessage().isBlank()) {
            detail += ": " + ex.getMessage();
        }
        Throwable cause = ex.getCause();
        if (cause != null && cause.getMessage() != null) {
            detail += " — ok: " + cause.getMessage();
        }

        return build(HttpStatus.INTERNAL_SERVER_ERROR, OwnStatusCodeEnum.INTERNAL_ERROR,
                "Szerverhiba: " + detail, request, null);
    }

    private ErrorResponseDTO.FieldErrorDTO toFieldError(FieldError fe) {
        return ErrorResponseDTO.FieldErrorDTO.builder()
                .field(fe.getField())
                .rejectedValue(fe.getRejectedValue())
                .message(fe.getDefaultMessage())
                .build();
    }

    private ErrorResponseDTO.FieldErrorDTO toFieldError(ConstraintViolation<?> v) {
        return ErrorResponseDTO.FieldErrorDTO.builder()
                .field(v.getPropertyPath().toString())
                .rejectedValue(v.getInvalidValue())
                .message(v.getMessage())
                .build();
    }

    private ResponseEntity<ErrorResponseDTO> build(HttpStatus status, OwnStatusCodeEnum errorCode, String message,
                                                   HttpServletRequest request,
                                                   List<ErrorResponseDTO.FieldErrorDTO> fieldErrors) {
        ErrorResponseDTO body = ErrorResponseDTO.builder()
                .httpStatusCode(status.value())
                .ownStatusCode(errorCode.getCode())
                .message(message)
                .timestamp(LocalDateTime.now())
                .path(request != null ? request.getRequestURI() : null)
                .fieldErrors(fieldErrors != null && !fieldErrors.isEmpty() ? fieldErrors : null)
                .build();
        return ResponseEntity.status(status).body(body);
    }
}
