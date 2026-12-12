package org.example.models.repository;

import org.example.models.dto.ClientDTOs.TopSenderDTO;
import org.example.models.entity.Client;
import org.example.models.enums.ClientStatusEnum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    Optional<Client> findByIdAndStatus(Long id, ClientStatusEnum status);

    Optional<Client> findByEmailAndStatus(String email, ClientStatusEnum status);

    boolean existsByEmail(String email);

    List<Client> findAllByStatusOrderByClientNameAsc(ClientStatusEnum status);

    Page<Client> findAllByStatus(ClientStatusEnum status, Pageable pageable);

    long countByStatus(ClientStatusEnum status);

    @Query("""
            SELECT c.email
            FROM Client c
            WHERE c.status = org.example.models.enums.ClientStatusEnum.ACTIVE
              AND NOT EXISTS (
                  SELECT p FROM Parcel p
                  WHERE p.sender = c AND p.createdAt >= :fromDate
              )
            ORDER BY c.email
            """)
    List<String> findEmailsOfClientsWithNoParcelsSince(@Param("fromDate") LocalDateTime fromDate);

    @Query("""
            SELECT new org.example.models.dto.ClientDTOs.TopSenderDTO(c.clientName, COUNT(p))
            FROM Parcel p
            JOIN p.sender c
            WHERE p.deleted = false
              AND c.status = org.example.models.enums.ClientStatusEnum.ACTIVE
            GROUP BY c.id, c.clientName
            ORDER BY COUNT(p) DESC
            """)
    List<TopSenderDTO> findTopSenders(Pageable pageable);
}
