package org.example.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.web.ErrorResponses;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** 403 válasz egységes JSON formában (a szerepkör nem jogosult a műveletre). */
@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ErrorResponses errorResponses;

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        errorResponses.write(response, request, HttpStatus.FORBIDDEN, OwnStatusCodeEnum.FORBIDDEN,
                "Nincs jogosultságod ehhez a művelethez.");
    }
}
