package com.evmap.repository;

import com.evmap.entity.StationOperator;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StationOperatorRepository extends JpaRepository<StationOperator, Long> {
    Optional<StationOperator> findByNameIgnoreCase(String name);
}
