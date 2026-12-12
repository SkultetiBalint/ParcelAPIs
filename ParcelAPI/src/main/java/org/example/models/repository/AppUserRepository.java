package org.example.models.repository;

import org.example.models.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByClientId(Long clientId);

    Optional<AppUser> findByClientId(Long clientId);

    List<AppUser> findAllByOrderByUsernameAsc();
}
