package org.example.models.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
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
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "parcels")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Parcel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parcel_number", nullable = false, unique = true)
    private String parcelNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sender_email", referencedColumnName = "email")
    private Client sender;

    @ManyToOne(optional = false)
    @JoinColumn(name = "receiver_email", referencedColumnName = "email")
    private Client receiver;

    @ManyToOne
    @JoinColumn(name = "target_apm_id")
    private Apm targetApm;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_status", nullable = false)
    private ParcelStatusEnum currentStatus = ParcelStatusEnum.REGISTERED;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal weight;

    @Enumerated(EnumType.STRING)
    @Column(name = "size_category", nullable = false)
    private ParcelSizeCategoryEnum sizeCategory;

    @Column(name = "pickup_code")
    private String pickupCode;

    @Column(name = "pickup_deadline")
    private LocalDateTime pickupDeadline;

    @Column(name = "delivered_to_apm_at")
    private LocalDateTime deliveredToApmAt;

    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;

    @Column(nullable = false)
    private boolean deleted = false;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "parcel", cascade = CascadeType.ALL)
    @JsonIgnore
    private List<Tracking> trackings = new ArrayList<>();
}
