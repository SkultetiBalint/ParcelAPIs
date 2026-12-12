package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.CurrentUserDTO;
import org.example.models.dto.LoginDTO;
import org.example.models.dto.LoginResponseDTO;
import org.example.security.AppUserPrincipal;
import org.example.security.LoginRateLimiter;
import org.example.service.AuthService;
import org.example.web.ClientIpResolver;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Hitelesítés")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final LoginRateLimiter loginRateLimiter;

    @Operation(summary = "Bejelentkezés", description = "JWT-t ad vissza. IP-címenként korlátozott (429).")
    @PostMapping("/login")
    public LoginResponseDTO login(@Valid @RequestBody LoginDTO dto, HttpServletRequest request) {
        String clientIp = ClientIpResolver.resolve(request);
        loginRateLimiter.recordAttempt(clientIp);
        LoginResponseDTO response = authService.login(dto);
        loginRateLimiter.reset(clientIp);
        return response;
    }

    @Operation(summary = "A bejelentkezett felhasználó adatai")
    @GetMapping("/me")
    public CurrentUserDTO me(@AuthenticationPrincipal AppUserPrincipal principal) {
        return authService.currentUser(principal);
    }
}
