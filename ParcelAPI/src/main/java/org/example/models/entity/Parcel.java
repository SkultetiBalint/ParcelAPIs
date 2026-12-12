package org.example.models.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.models.enums.ParcelSizeCategoryEnum;
import org.example.models.enums.ParcelStatusEnum;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Csomag. A státuszváltásokat kizárólag a ParcelService végzi a
 * {@link ParcelStatusEnum#canTransitionTo} szabályai szerint.
 */
@Entity
@Table(name = "parcels")
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Parcel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parcel_number", nullable = false, unique = true, length = 50)
    private String parcelNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sender_email", referencedColumnName = "email", nullable = false)
    private Client sender;

    @ManyToOne(optional = false)
    @JoinColumn(name = "receiver_email", referencedColumnName = "email", nullable = false)
    private Client receiver;

    @ManyToOne(optional = false)
    @JoinColumn(name = "target_apm_id", nullable = false)
    private Apm targetApm;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_status", nullable = false, length = 30)
    private ParcelStatusEnum currentStatus = ParcelStatusEnum.REGISTERED;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal weight;

    @Enumerated(EnumType.STRING)
    @Column(name = "size_category", nullable = false, length = 20)
    private ParcelSizeCategoryEnum sizeCategory;

    @Column(name = "pickup_code", length = 20)
    private String pickupCode;

    @Column(name = "pickup_deadline")
    private LocalDateTime pickupDeadline;

    @Column(name = "delivered_to_apm_at")
    private LocalDateTime deliveredToApmAt;

    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;

    @Column(nullable = false)
    private boolean deleted = false;

    @Version
    @Column(nullable = false)
    private Long version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public boolean involvesClient(Long clientId) {
        return clientId != null
                && (clientId.equals(sender.getId()) || clientId.equals(receiver.getId()));
    }

    public boolean isReceiver(Long clientId) {
        return clientId != null && clientId.equals(receiver.getId());
    }
}
