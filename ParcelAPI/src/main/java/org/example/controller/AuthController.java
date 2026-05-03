package org.example.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.LoginDTO;
import org.example.models.dto.LoginResponseDTO;
import org.example.models.enums.ClientRoleEnum;
import org.example.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final JwtUtil jwtUtil;

    @Value("${app.auth.admin.username}")
    private String adminUsername;

    @Value("${app.auth.admin.password}")
    private String adminPassword;

    @Value("${app.auth.operator.username}")
    private String operatorUsername;

    @Value("${app.auth.operator.password}")
    private String operatorPassword;

    @Value("${app.auth.client.username}")
    private String clientUsername;

    @Value("${app.auth.client.password}")
    private String clientPassword;

    @PostMapping("/login")
    public LoginResponseDTO login(@Valid @RequestBody LoginDTO dto) {
        if (adminUsername.equals(dto.getUsername()) && adminPassword.equals(dto.getPassword())) {
            return buildResponse(adminUsername, ClientRoleEnum.ADMIN);
        }

        if (operatorUsername.equals(dto.getUsername()) && operatorPassword.equals(dto.getPassword())) {
            return buildResponse(operatorUsername, ClientRoleEnum.OPERATOR);
        }

        if (clientUsername.equals(dto.getUsername()) && clientPassword.equals(dto.getPassword())) {
            return buildResponse(clientUsername, ClientRoleEnum.CLIENT);
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }

    private LoginResponseDTO buildResponse(String username, ClientRoleEnum role) {
        return LoginResponseDTO.builder()
                .token(jwtUtil.generateToken(username, role.name()))
                .username(username)
                .role(role.name())
                .build();
    }
}
