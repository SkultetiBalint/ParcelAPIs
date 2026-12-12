package org.example.models.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Csomagautomata. A {@code version} mező optimista zárolást ad: két párhuzamos
 * kiszállítás nem tudja ugyanazt az utolsó szabad helyet lefoglalni.
 */
@Entity
@Table(name = "apms")
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Apm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "apm_code", nullable = false, unique = true, length = 50)
    private String apmCode;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(length = 20)
    private String zipcode;

    @Column(nullable = false, length = 120)
    private String city;

    @Column(nullable = false)
    private Integer capacity;

    @Column(name = "current_load", nullable = false)
    private Integer currentLoad = 0;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    @Column(nullable = false)
    private Long version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public boolean hasFreeSlot() {
        return currentLoad < capacity;
    }

    public void occupySlot() {
        currentLoad = currentLoad + 1;
    }

    public void releaseSlot() {
        if (currentLoad > 0) {
            currentLoad = currentLoad - 1;
        }
    }
}
