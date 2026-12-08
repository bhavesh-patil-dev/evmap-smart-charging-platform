package com.evmap.repository;

import com.evmap.entity.ExternalDataSource;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ExternalDataSourceRepository extends JpaRepository<ExternalDataSource, Long> {
    Optional<ExternalDataSource> findBySourceCode(String sourceCode);
}
