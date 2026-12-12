package org.example.models.repository;

import org.example.models.entity.Apm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApmRepository extends JpaRepository<Apm, Long> {

    boolean existsByApmCode(String apmCode);

    Optional<Apm> findByIdAndActiveTrue(Long id);

    long countByActiveTrue();

    @Query("""
            SELECT COUNT(a) FROM Apm a
            WHERE a.active = true AND a.currentLoad >= a.capacity
            """)
    long countFullActive();

    List<Apm> findAllByActiveTrue();

    List<Apm> findAllByOrderByApmCodeAsc();
}
