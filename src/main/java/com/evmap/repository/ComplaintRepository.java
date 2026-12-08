package com.evmap.repository;

import com.evmap.entity.Complaint;
import com.evmap.entity.enums.ComplaintStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    Page<Complaint> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<Complaint> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByStatus(ComplaintStatus status);
}
