package org.example.controller;

import lombok.RequiredArgsConstructor;
import org.example.models.dto.NotificationDTOs.NotificationResponseDTO;
import org.example.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/client/{clientId}")
    public List<NotificationResponseDTO> getNotificationsByClient(@PathVariable Long clientId) {
        return notificationService.getNotificationsForClient(clientId);
    }

    @PatchMapping("/{id}/read")
    public NotificationResponseDTO markAsRead(@PathVariable Long id) {
        return notificationService.markAsRead(id);
    }
}
