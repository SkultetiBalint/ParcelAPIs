package org.example.models.repository;

import org.example.models.entity.Event;
import org.example.models.enums.EventStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findAllByStatus(EventStatusEnum status);

    Optional<Event> findByIdAndStatus(Long id, EventStatusEnum status);
}
