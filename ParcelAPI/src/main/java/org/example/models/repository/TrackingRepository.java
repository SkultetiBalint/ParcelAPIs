package org.example.models.repository;

import org.example.models.entity.Tracking;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TrackingRepository extends JpaRepository<Tracking, Long> {

    List<Tracking> findAllByDeletedFalse();

    Optional<Tracking> findByIdAndDeletedFalse(Long id);

    //2. Alkalmazás

    List<Tracking> findAllByParcelIdAndDeletedFalse(Long parcelId, Sort sort);


}
