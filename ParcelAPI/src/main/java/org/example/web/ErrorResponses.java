package org.example.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.ErrorResponseDTO;
import org.example.models.enums.OwnStatusCodeEnum;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Az egységes hibaválasz előállítása. A GlobalExceptionHandler és a biztonsági
 * szűrők (401, 403) is ezt használják, így minden hiba azonos szerkezetű.
 */
@Component
@RequiredArgsConstructor
public class ErrorResponses {

    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ErrorResponseDTO build(HttpStatus status,
                                  OwnStatusCodeEnum code,
                                  String message,
                                  HttpServletRequest request,
                                  List<ErrorResponseDTO.FieldErrorDTO> fieldErrors) {
        return ErrorResponseDTO.builder()
                .httpStatusCode(status.value())
                .ownStatusCode(code.getCode())
                .message(message)
                .timestamp(LocalDateTime.now(clock))
                .path(request != null ? request.getRequestURI() : null)
                .requestId(RequestIdFilter.currentRequestId())
                .fieldErrors(fieldErrors == null || fieldErrors.isEmpty() ? null : fieldErrors)
                .build();
    }

    public void write(HttpServletResponse response,
                      HttpServletRequest request,
                      HttpStatus status,
                      OwnStatusCodeEnum code,
                      String message) throws IOException {
        ErrorResponseDTO body = build(status, code, message, request, null);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
