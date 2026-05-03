package org.example.exception;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import feign.RetryableException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gateway-szintű hibakezelő. A Feign hívásokból érkező downstream hibákat (4xx, 5xx)
 * <b>átlátszóan</b> visszaadja a kliensnek — vagyis ha a ParcelAPI 400-at küld
 * mezőszintű validációs hibákkal, akkor a kliens is 400-at fog kapni a teljes
 * ErrorResponseDTO-val. Anélkül, hogy itt ez a handler lenne, a Feign dobott
 * RuntimeException-jei a Spring default mechanizmusa miatt 500-ként jelennének meg
 * a frontenden, ami félrevezető.
 */
@Slf4j
@RestControllerAdvice
public class GatewayExceptionHandler {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * A backendtől érkezett HTTP hibák (4xx/5xx) átlátszó továbbítása.
     */
    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Object> handleFeign(FeignException ex, HttpServletRequest request) {
        int status = ex.status();
        if (status <= 0) {
            // Nincs HTTP válasz — kapcsolódási hiba a downstream felé.
            log.error("Downstream connection failed for {}: {}", request.getRequestURI(), ex.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(buildFallback(HttpStatus.BAD_GATEWAY,
                            "A háttérszolgáltatás nem elérhető", request));
        }

        HttpStatus httpStatus;
        try {
            httpStatus = HttpStatus.valueOf(status);
        } catch (IllegalArgumentException ignore) {
            httpStatus = HttpStatus.BAD_GATEWAY;
        }

        // Megőrizzük a downstream válaszbody-t és tartalom-típust.
        byte[] rawBody = ex.responseBody().map(bb -> {
            byte[] arr = new byte[bb.remaining()];
            bb.get(arr);
            return arr;
        }).orElse(new byte[0]);

        String body = new String(rawBody, StandardCharsets.UTF_8);

        if (httpStatus.is5xxServerError()) {
            log.error("Downstream {}xx for {}: status={} body={}",
                    httpStatus.value() / 100, request.getRequestURI(), httpStatus.value(), body);
        } else {
            log.warn("Downstream {}xx for {}: status={} body={}",
                    httpStatus.value() / 100, request.getRequestURI(), httpStatus.value(), body);
        }

        if (body.isEmpty()) {
            return ResponseEntity.status(httpStatus)
                    .body(buildFallback(httpStatus, httpStatus.getReasonPhrase(), request));
        }

        // Ha JSON, akkor objektumként továbbítjuk a frontendnek (a body változatlan szerkezettel megy).
        try {
            JsonNode json = OBJECT_MAPPER.readTree(body);
            return ResponseEntity.status(httpStatus)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json);
        } catch (Exception parseError) {
            // Nem JSON: nyers szövegként küldjük el.
            return ResponseEntity.status(httpStatus)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(body);
        }
    }

    @ExceptionHandler(RetryableException.class)
    public ResponseEntity<Object> handleRetryable(RetryableException ex, HttpServletRequest request) {
        // RetryableException = a Feign nem tudta kapcsolatba lépni a backendet (timeout, hálózati hiba,
        // vagy alacsonyabb szintű HTTP probléma — pl. nem támogatott metódus). Eltérő üzenetek
        // kategóriánként, hogy a frontend érdemi információt mutasson a felhasználónak.
        String msg = ex.getMessage() == null ? "" : ex.getMessage();
        HttpStatus status;
        String userMessage;
        if (msg.contains("Invalid HTTP method")) {
            status = HttpStatus.BAD_GATEWAY;
            userMessage = "A gateway HTTP kliense nem támogatja a metódust: " + msg;
        } else if (msg.toLowerCase().contains("timeout") || msg.toLowerCase().contains("timed out")) {
            status = HttpStatus.GATEWAY_TIMEOUT;
            userMessage = "A háttérszolgáltatás időtúllépést okozott";
        } else if (msg.toLowerCase().contains("connect")) {
            status = HttpStatus.BAD_GATEWAY;
            userMessage = "A háttérszolgáltatás nem érhető el";
        } else {
            status = HttpStatus.BAD_GATEWAY;
            userMessage = "A gateway nem tudott kapcsolódni: " + msg;
        }
        log.error("Feign retryable error for {}: {}", request.getRequestURI(), msg);
        return ResponseEntity.status(status).body(buildFallback(status, userMessage, request));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleOther(Exception ex, HttpServletRequest request) {
        log.error("Unexpected gateway error on {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(buildFallback(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Gateway hiba: " + ex.getClass().getSimpleName()
                                + (ex.getMessage() != null ? " — " + ex.getMessage() : ""),
                        request));
    }

    private Map<String, Object> buildFallback(HttpStatus status, String message, HttpServletRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("httpStatusCode", status.value());
        body.put("ownStatusCode", status.is4xxClientError() ? 2000 : 9999);
        body.put("message", message);
        body.put("timestamp", LocalDateTime.now().toString());
        if (request != null) {
            body.put("path", request.getRequestURI());
        }
        return body;
    }
}
