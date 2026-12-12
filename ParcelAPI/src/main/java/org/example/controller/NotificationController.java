package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.example.models.dto.NotificationDTOs.NotificationResponseDTO;
import org.example.security.AppUserPrincipal;
import org.example.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Értesítések")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "A bejelentkezett ügyfél értesítései")
    @GetMapping("/me")
    public List<NotificationResponseDTO> getMyNotifications(@AuthenticationPrincipal AppUserPrincipal actor) {
        return notificationService.getMyNotifications(actor);
    }

    @Operation(summary = "Egy ügyfél értesítései (ADMIN, OPERATOR)")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public List<NotificationResponseDTO> getNotificationsForClient(@RequestParam Long clientId) {
        return notificationService.getNotificationsForClient(clientId);
    }

    @Operation(summary = "Értesítés olvasottnak jelölése", description = "Ügyfél csak a sajátját jelölheti.")
    @PatchMapping("/{id}/read")
    public NotificationResponseDTO markAsRead(@PathVariable Long id,
                                              @AuthenticationPrincipal AppUserPrincipal actor) {
        return notificationService.markAsRead(id, actor);
    }
}
