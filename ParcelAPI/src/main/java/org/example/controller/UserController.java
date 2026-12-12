package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.UserDTOs.UserCreateDTO;
import org.example.models.dto.UserDTOs.UserResponseDTO;
import org.example.security.AppUserPrincipal;
import org.example.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Felhasználói fiókok")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    @Operation(summary = "Fiókok listája (ADMIN)")
    @GetMapping
    public List<UserResponseDTO> getUsers() {
        return userService.getUsers();
    }

    @Operation(summary = "Új fiók (ADMIN)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponseDTO createUser(@Valid @RequestBody UserCreateDTO dto,
                                      @AuthenticationPrincipal AppUserPrincipal actor) {
        return userService.createUser(dto, actor);
    }

    @Operation(summary = "Fiók engedélyezése vagy letiltása (ADMIN)")
    @PatchMapping("/{id}/enabled")
    public UserResponseDTO setEnabled(@PathVariable Long id,
                                      @RequestParam boolean value,
                                      @AuthenticationPrincipal AppUserPrincipal actor) {
        return userService.setEnabled(id, value, actor);
    }
}
