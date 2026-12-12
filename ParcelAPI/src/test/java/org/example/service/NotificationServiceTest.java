package org.example.service;

import org.example.exception.NotFoundException;
import org.example.models.entity.Notification;
import org.example.models.enums.NotificationTypeEnum;
import org.example.models.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.example.support.TestFixtures.CLOCK;
import static org.example.support.TestFixtures.OTHER_CLIENT_ID;
import static org.example.support.TestFixtures.RECEIVER_ID;
import static org.example.support.TestFixtures.client;
import static org.example.support.TestFixtures.clientUser;
import static org.example.support.TestFixtures.operator;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock private NotificationRepository notificationRepository;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(notificationRepository, CLOCK);
    }

    private Notification stored() {
        Notification notification = new Notification();
        notification.setId(50L);
        notification.setClient(client(RECEIVER_ID, "receiver@example.hu"));
        notification.setType(NotificationTypeEnum.PARCEL_CREATED);
        notification.setTitle("Cím");
        notification.setMessage("Üzenet");
        when(notificationRepository.findById(50L)).thenReturn(Optional.of(notification));
        return notification;
    }

    @Test
    void ownerCanMarkAsRead() {
        Notification notification = stored();

        assertThat(service.markAsRead(50L, clientUser(RECEIVER_ID)).isRead()).isTrue();
        assertThat(notification.isRead()).isTrue();
    }

    @Test
    void staffCanMarkAnyAsRead() {
        stored();

        assertThat(service.markAsRead(50L, operator()).isRead()).isTrue();
    }

    @Test
    void otherClientGetsNotFound_andNothingChanges() {
        Notification notification = stored();

        assertThatThrownBy(() -> service.markAsRead(50L, clientUser(OTHER_CLIENT_ID)))
                .isInstanceOf(NotFoundException.class);
        assertThat(notification.isRead()).isFalse();
    }

    @Test
    void myNotificationsUsesTheLoggedInClient() {
        when(notificationRepository.findAllByClientIdOrderByCreatedAtDesc(RECEIVER_ID)).thenReturn(List.of());

        assertThat(service.getMyNotifications(clientUser(RECEIVER_ID))).isEmpty();
    }
}
