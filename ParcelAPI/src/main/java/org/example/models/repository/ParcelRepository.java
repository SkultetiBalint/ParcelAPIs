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

    List<Parcel> findAllByDeletedFalse();

    Optional<Parcel> findByIdAndDeletedFalse(Long id);

    Optional<Parcel> findByParcelNumberAndDeletedFalse(String parcelNumber);

    //2. Alkalmazáshoz

    List<Parcel> findAllBySenderEmailAndDeletedFalse(String email);

    List<Parcel> findAllByReceiverEmailAndDeletedFalse(String email);

    // === Dashboard statisztikák ===

    long countByDeletedFalse();

    long countByCurrentStatusAndDeletedFalse(ParcelStatusEnum status);

    long countByCreatedAtAfterAndDeletedFalse(LocalDateTime from);

    @Query("""
        SELECT p.currentStatus AS status, COUNT(p) AS count
        FROM Parcel p
        WHERE p.deleted = false
        GROUP BY p.currentStatus
    """)
    List<Object[]> countGroupedByStatus();

    @Query("""
        SELECT p.sizeCategory AS size, COUNT(p) AS count
        FROM Parcel p
        WHERE p.deleted = false
        GROUP BY p.sizeCategory
    """)
    List<Object[]> countGroupedBySize();

    @Query("""
        SELECT FUNCTION('DATE', p.createdAt) AS day, COUNT(p) AS count
        FROM Parcel p
        WHERE p.deleted = false AND p.createdAt >= :fromDate
        GROUP BY FUNCTION('DATE', p.createdAt)
        ORDER BY FUNCTION('DATE', p.createdAt) ASC
    """)
    List<Object[]> countGroupedByDay(@Param("fromDate") LocalDateTime fromDate);

    List<Parcel> findTop10ByDeletedFalseOrderByCreatedAtDesc();

    @Query("""
        SELECT p FROM Parcel p
        WHERE p.deleted = false
        ORDER BY p.createdAt DESC
    """)
    List<Parcel> findRecent(Pageable pageable);
}

