package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.models.dto.LoginDTO;
import org.example.security.JwtUtil;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final JwtUtil jwtUtil;

    @PostMapping("/login")
    public String login(@RequestBody LoginDTO dto) {

        if ("apiuser".equals(dto.getUsername())
                && "apipass".equals(dto.getPassword())) {

            return jwtUtil.generateToken(dto.getUsername());
        }

        throw new RuntimeException("Invalid credentials");
    }
}
