package com.showsphere.repository;

import com.showsphere.entity.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShowRepository extends JpaRepository<Show, Long> {

    List<Show> findByActiveTrueOrderByShowTimeAsc();

    /** Pessimistic read lock - prevents dirty reads during booking initiation */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT s FROM Show s WHERE s.id = :id")
    Optional<Show> findByIdWithLock(@Param("id") Long id);

    List<Show> findByVenueIdAndActiveTrue(Long venueId);
}
