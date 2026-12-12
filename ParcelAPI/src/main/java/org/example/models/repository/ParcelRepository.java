package org.example.models.repository;

import org.example.models.entity.Parcel;
import org.example.models.enums.ParcelStatusEnum;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ParcelRepository extends JpaRepository<Parcel, Long> {

    List<Parcel> findAllByDeletedFalseOrderByCreatedAtDesc();

    /** Egy ügyfél saját csomagjai: amelyeknek feladója vagy címzettje. */
    @Query("""
            SELECT p FROM Parcel p
            WHERE p.deleted = false
              AND (p.sender.id = :clientId OR p.receiver.id = :clientId)
            ORDER BY p.createdAt DESC
            """)
    List<Parcel> findAllForClient(@Param("clientId") Long clientId);

    Optional<Parcel> findByIdAndDeletedFalse(Long id);

    boolean existsByParcelNumber(String parcelNumber);

    /** A lejárat-ellenőrző job lekérdezése (részleges index: ix_parcels_ready_deadline). */
    @Query("""
            SELECT p FROM Parcel p
            WHERE p.deleted = false
              AND p.currentStatus = org.example.models.enums.ParcelStatusEnum.READY_FOR_PICKUP
              AND p.pickupDeadline < :now
            """)
    List<Parcel> findOverdueReadyForPickup(@Param("now") LocalDateTime now);

    // === Dashboard statisztikák ===

    long countByDeletedFalse();

    long countByCurrentStatusAndDeletedFalse(ParcelStatusEnum status);

    long countByCreatedAtAfterAndDeletedFalse(LocalDateTime from);

    @Query("""
            SELECT p.currentStatus, COUNT(p)
            FROM Parcel p
            WHERE p.deleted = false
            GROUP BY p.currentStatus
            """)
    List<Object[]> countGroupedByStatus();

    @Query("""
            SELECT p.sizeCategory, COUNT(p)
            FROM Parcel p
            WHERE p.deleted = false
            GROUP BY p.sizeCategory
            """)
    List<Object[]> countGroupedBySize();

    @Query("""
            SELECT FUNCTION('DATE', p.createdAt), COUNT(p)
            FROM Parcel p
            WHERE p.deleted = false AND p.createdAt >= :fromDate
            GROUP BY FUNCTION('DATE', p.createdAt)
            """)
    List<Object[]> countGroupedByDay(@Param("fromDate") LocalDateTime fromDate);

    @Query("""
            SELECT p FROM Parcel p
            WHERE p.deleted = false
            ORDER BY p.createdAt DESC
            """)
    List<Parcel> findRecent(Pageable pageable);
}
