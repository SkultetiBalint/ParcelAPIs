package org.example.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.web.ErrorResponses;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** 401 válasz egységes JSON formában (hiányzó, lejárt vagy érvénytelen token). */
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ErrorResponses errorResponses;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        errorResponses.write(response, request, HttpStatus.UNAUTHORIZED, OwnStatusCodeEnum.UNAUTHORIZED,
                "Hitelesítés szükséges. Jelentkezz be újra.");
    }
}
