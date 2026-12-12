package org.example.service;

import lombok.RequiredArgsConstructor;
import org.example.exception.NotFoundException;
import org.example.models.dto.NotificationDTOs.NotificationResponseDTO;
import org.example.models.entity.Client;
import org.example.models.entity.Notification;
import org.example.models.entity.Parcel;
import org.example.models.enums.NotificationChannelEnum;
import org.example.models.enums.NotificationTypeEnum;
import org.example.models.enums.OwnStatusCodeEnum;
import org.example.models.repository.NotificationRepository;
import org.example.security.AppUserPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Alkalmazáson belüli értesítések. Egy CLIENT csak a saját értesítéseit látja
 * és jelölheti olvasottnak; ADMIN és OPERATOR bármely ügyfélét.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    @Transactional
    public Notification createNotification(Client client, Parcel parcel, NotificationTypeEnum type,
                                           String title, String message) {
        Notification notification = new Notification();
        notification.setClient(client);
        notification.setParcel(parcel);
        notification.setChannel(NotificationChannelEnum.IN_APP);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        notification.setSentAt(LocalDateTime.now(clock));
        return notificationRepository.save(notification);
    }

    /** A bejelentkezett ügyfél saját értesítései (nem ügyfél fióknál üres lista). */
    @Transactional(readOnly = true)
    public List<NotificationResponseDTO> getMyNotifications(AppUserPrincipal actor) {
        if (actor.getClientId() == null) {
            return List.of();
        }
        return getNotificationsForClient(actor.getClientId());
    }

    @Transactional(readOnly = true)
    public List<NotificationResponseDTO> getNotificationsForClient(Long clientId) {
        return notificationRepository.findAllByClientIdOrderByCreatedAtDesc(clientId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public NotificationResponseDTO markAsRead(Long id, AppUserPrincipal actor) {
        Notification notification = notificationRepository.findById(id)
                .filter(n -> actor.isStaff() || n.getClient().getId().equals(actor.getClientId()))
                .orElseThrow(() -> new NotFoundException(
                        OwnStatusCodeEnum.NOTIFICATION_NOT_FOUND, "Az értesítés nem található."));
        notification.setRead(true);
        return toDto(notification);
    }

    private NotificationResponseDTO toDto(Notification notification) {
        return NotificationResponseDTO.builder()
                .id(notification.getId())
                .clientId(notification.getClient().getId())
                .parcelId(notification.getParcel() != null ? notification.getParcel().getId() : null)
                .channel(notification.getChannel())
                .type(notification.getType())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .read(notification.isRead())
                .sentAt(notification.getSentAt())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
