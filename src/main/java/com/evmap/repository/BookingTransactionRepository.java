package com.evmap.repository;

import com.evmap.entity.BookingTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BookingTransactionRepository extends JpaRepository<BookingTransaction, Long> {
    Optional<BookingTransaction> findByBookingId(Long bookingId);
}
