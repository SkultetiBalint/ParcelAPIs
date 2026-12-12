package org.example.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.models.dto.ErrorResponseDTO;
import org.example.models.dto.ErrorResponseDTO.FieldErrorDTO;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.web.ErrorResponses;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/**
 * Globális hibakezelő: minden hibát az egységes {@link ErrorResponseDTO} szerkezetre képez.
 * A kliens soha nem kap belső részletet (kivételosztály, SQL, stack trace, beküldött érték);
 * a váratlan hibák teljes leírása csak a logba kerül, a requestId alapján visszakereshetően.
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ErrorResponses errorResponses;

    // ---- Üzleti hibák ---------------------------------------------------------

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        log.info("Nem található: {}", ex.getErrorCode());
        return respond(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(), request, null);
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponseDTO> handleBadRequest(BadRequestException ex, HttpServletRequest request) {
        log.info("Elutasított kérés: {}", ex.getErrorCode());
        return respond(HttpStatus.BAD_REQUEST, ex.getErrorCode(), ex.getMessage(), request, null);
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorResponseDTO> handleConflict(ConflictException ex, HttpServletRequest request) {
        log.info("Ütközés: {}", ex.getErrorCode());
        return respond(HttpStatus.CONFLICT, ex.getErrorCode(), ex.getMessage(), request, null);
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ErrorResponseDTO> handleInvalidCredentials(InvalidCredentialsException ex,
                                                                     HttpServletRequest request) {
        return respond(HttpStatus.UNAUTHORIZED, OwnStatusCodeEnum.INVALID_CREDENTIALS, ex.getMessage(), request, null);
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ErrorResponseDTO> handleTooManyRequests(TooManyRequestsException ex,
                                                                  HttpServletRequest request) {
        long seconds = Math.max(1, ex.getRetryAfter().toSeconds());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(seconds))
                .body(errorResponses.build(HttpStatus.TOO_MANY_REQUESTS, OwnStatusCodeEnum.RATE_LIMITED,
                        ex.getMessage(), request, null));
    }

    // ---- Validáció és hibás kérés ----------------------------------------------

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseDTO> handleBodyValidation(MethodArgumentNotValidException ex,
                                                                 HttpServletRequest request) {
        List<FieldErrorDTO> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::toFieldError)
                .toList();
        return validationError(fieldErrors, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodValidation(HandlerMethodValidationException ex,
                                                                   HttpServletRequest request) {
        List<FieldErrorDTO> fieldErrors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new FieldErrorDTO(parameterName(result.getMethodParameter().getParameterName()),
                                messageOf(error))))
                .toList();
        return validationError(fieldErrors, request);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleConstraintViolation(ConstraintViolationException ex,
                                                                      HttpServletRequest request) {
        List<FieldErrorDTO> fieldErrors = ex.getConstraintViolations().stream()
                .map(GlobalExceptionHandler::toFieldError)
                .toList();
        return validationError(fieldErrors, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDTO> handleNotReadable(HttpMessageNotReadableException ex,
                                                              HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.BAD_REQUEST,
                "Hibás vagy értelmezhetetlen kéréstörzs.", request, null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponseDTO> handleMissingParameter(MissingServletRequestParameterException ex,
                                                                   HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.BAD_REQUEST,
                "Hiányzó paraméter: " + ex.getParameterName(), request, null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDTO> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                               HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.BAD_REQUEST,
                "Érvénytelen paraméterérték: " + ex.getName(), request, null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                                     HttpServletRequest request) {
        return respond(HttpStatus.METHOD_NOT_ALLOWED, OwnStatusCodeEnum.METHOD_NOT_ALLOWED,
                "A(z) " + ex.getMethod() + " metódus ezen az útvonalon nem támogatott.", request, null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponseDTO> handleMediaType(HttpMediaTypeNotSupportedException ex,
                                                            HttpServletRequest request) {
        return respond(HttpStatus.UNSUPPORTED_MEDIA_TYPE, OwnStatusCodeEnum.UNSUPPORTED_MEDIA_TYPE,
                "Nem támogatott tartalomtípus. Használj application/json formátumot.", request, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponseDTO> handleNoResource(NoResourceFoundException ex, HttpServletRequest request) {
        return respond(HttpStatus.NOT_FOUND, OwnStatusCodeEnum.RESOURCE_NOT_FOUND,
                "A kért útvonal nem létezik.", request, null);
    }

    // ---- Biztonság (metódusszintű @PreAuthorize) --------------------------------

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponseDTO> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return respond(HttpStatus.FORBIDDEN, OwnStatusCodeEnum.FORBIDDEN,
                "Nincs jogosultságod ehhez a művelethez.", request, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponseDTO> handleAuthentication(AuthenticationException ex,
                                                                 HttpServletRequest request) {
        return respond(HttpStatus.UNAUTHORIZED, OwnStatusCodeEnum.UNAUTHORIZED,
                "Hitelesítés szükséges. Jelentkezz be újra.", request, null);
    }

    // ---- Adatbázis ---------------------------------------------------------------

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponseDTO> handleOptimisticLock(ObjectOptimisticLockingFailureException ex,
                                                                 HttpServletRequest request) {
        log.info("Párhuzamos módosítás: {}", ex.getPersistentClassName());
        return respond(HttpStatus.CONFLICT, OwnStatusCodeEnum.CONCURRENT_MODIFICATION,
                "Az adatot időközben más módosította. Frissítsd az oldalt, és próbáld újra.", request, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDTO> handleDataIntegrity(DataIntegrityViolationException ex,
                                                                HttpServletRequest request) {
        log.warn("Adatintegritási hiba", ex);
        return respond(HttpStatus.CONFLICT, OwnStatusCodeEnum.CONFLICT,
                "A művelet ütközik a meglévő adatokkal.", request, null);
    }

    // ---- Minden más ------------------------------------------------------------

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDTO> handleUnexpected(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse errorResponse && errorResponse.getStatusCode().is4xxClientError()) {
            // A Spring saját 4xx kivételei (pl. hiányzó fejléc): a státusz megmarad, a részlet nem.
            HttpStatusCode statusCode = errorResponse.getStatusCode();
            HttpStatus status = HttpStatus.resolve(statusCode.value());
            HttpStatus effective = status != null ? status : HttpStatus.BAD_REQUEST;
            return respond(effective, OwnStatusCodeEnum.BAD_REQUEST, "Hibás kérés.", request, null);
        }
        log.error("Váratlan hiba: {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, OwnStatusCodeEnum.INTERNAL_ERROR,
                "Váratlan hiba történt. Ha a hiba ismétlődik, jelezd a kérésazonosítóval együtt.",
                request, null);
    }

    // ---- Segédfüggvények ----------------------------------------------------------

    private ResponseEntity<ErrorResponseDTO> validationError(List<FieldErrorDTO> fieldErrors,
                                                             HttpServletRequest request) {
        log.info("Validációs hiba: {} mező", fieldErrors.size());
        return respond(HttpStatus.BAD_REQUEST, OwnStatusCodeEnum.VALIDATION_ERROR,
                "Érvénytelen adatok. Javítsd a megjelölt mezőket.", request, fieldErrors);
    }

    private ResponseEntity<ErrorResponseDTO> respond(HttpStatus status,
                                                     OwnStatusCodeEnum code,
                                                     String message,
                                                     HttpServletRequest request,
                                                     List<FieldErrorDTO> fieldErrors) {
        return ResponseEntity.status(status).body(errorResponses.build(status, code, message, request, fieldErrors));
    }

    private static FieldErrorDTO toFieldError(FieldError error) {
        return new FieldErrorDTO(error.getField(), error.getDefaultMessage());
    }

    private static FieldErrorDTO toFieldError(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath().toString();
        int lastDot = path.lastIndexOf('.');
        return new FieldErrorDTO(lastDot >= 0 ? path.substring(lastDot + 1) : path, violation.getMessage());
    }

    private static String parameterName(String name) {
        return name != null ? name : "parameter";
    }

    private static String messageOf(MessageSourceResolvable error) {
        return error.getDefaultMessage() != null ? error.getDefaultMessage() : "Érvénytelen érték";
    }
}
