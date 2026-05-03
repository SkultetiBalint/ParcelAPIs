package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.client.AuthClient;
import org.example.dto.LoginDTO;
import org.example.dto.LoginResponseDTO;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/gateway-api/auth")
public class GatewayAuthController {

    private final AuthClient authClient;

    @PostMapping("/login")
    public LoginResponseDTO login(@RequestBody LoginDTO dto) {
        return authClient.login(dto);
    }
}
