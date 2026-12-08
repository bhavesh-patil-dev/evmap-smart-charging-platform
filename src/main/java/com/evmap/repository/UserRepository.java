package com.evmap.repository;

import com.evmap.entity.User;
import com.evmap.entity.enums.RoleName;
import com.evmap.entity.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByRoleName(RoleName roleName);
    long countByStatus(UserStatus status);
    Page<User> findByRoleName(RoleName roleName, Pageable pageable);
}
