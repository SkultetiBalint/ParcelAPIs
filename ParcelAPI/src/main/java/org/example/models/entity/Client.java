package org.example.models.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.models.enums.ClientStatusEnum;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Ügyfél: csomag feladója vagy címzettje. A bejelentkezési fiók ({@link AppUser})
 * ettől külön entitás; egy CLIENT szerepkörű fiók legfeljebb egy ügyfélhez tartozik.
 */
@Entity
@Table(name = "clients")
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Client implements Serializable {

    // Hibernate igényli, mert a csomagok az e-mail (nem elsődleges kulcs) alapján hivatkoznak rá.
    @Serial
    private static final long serialVersionUID = 1L;


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "client_name", nullable = false, length = 200)
    private String clientName;

    @Column(length = 255)
    private String address;

    @Column(length = 20)
    private String zipcode;

    @Column(length = 120)
    private String city;

    @Column(length = 30)
    private String phone;

    /** Természetes kulcs: a csomagok erre hivatkoznak, ezért nem módosítható. */
    @Column(unique = true, nullable = false, updatable = false, length = 255)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClientStatusEnum status = ClientStatusEnum.ACTIVE;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
