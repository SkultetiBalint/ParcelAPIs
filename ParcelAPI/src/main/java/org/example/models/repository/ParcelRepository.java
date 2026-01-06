package org.example.models.repository;

import org.example.models.entity.Parcel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ParcelRepository extends JpaRepository<Parcel, Long> {

    List<Parcel> findAllByDeletedFalse();

    Optional<Parcel> findByIdAndDeletedFalse(Long id);

    //2. Alkalmazáshoz

    List<Parcel> findAllBySenderEmailAndDeletedFalse(String email);

    List<Parcel> findAllByReceiverEmailAndDeletedFalse(String email);
}

