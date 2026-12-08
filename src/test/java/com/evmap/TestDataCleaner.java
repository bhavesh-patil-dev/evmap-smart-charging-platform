package com.evmap;

import com.evmap.entity.Role;
import com.evmap.entity.enums.RoleName;
import com.evmap.repository.*;
import org.springframework.stereotype.Component;

@Component
public class TestDataCleaner {

    private final BookingTransactionRepository transactionRepository;
    private final BookingRepository bookingRepository;
    private final ComplaintRepository complaintRepository;
    private final ReviewRepository reviewRepository;
    private final FavouriteStationRepository favouriteRepository;
    private final NotificationRepository notificationRepository;
    private final StationSyncLogRepository syncLogRepository;
    private final ChargingStationRepository stationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public TestDataCleaner(BookingTransactionRepository transactionRepository,
                           BookingRepository bookingRepository,
                           ComplaintRepository complaintRepository,
                           ReviewRepository reviewRepository,
                           FavouriteStationRepository favouriteRepository,
                           NotificationRepository notificationRepository,
                           StationSyncLogRepository syncLogRepository,
                           ChargingStationRepository stationRepository,
                           UserRepository userRepository,
                           RoleRepository roleRepository) {
        this.transactionRepository = transactionRepository;
        this.bookingRepository = bookingRepository;
        this.complaintRepository = complaintRepository;
        this.reviewRepository = reviewRepository;
        this.favouriteRepository = favouriteRepository;
        this.notificationRepository = notificationRepository;
        this.syncLogRepository = syncLogRepository;
        this.stationRepository = stationRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    public void cleanAllAndEnsureRoles() {
        transactionRepository.deleteAll();
        bookingRepository.deleteAll();
        complaintRepository.deleteAll();
        reviewRepository.deleteAll();
        favouriteRepository.deleteAll();
        notificationRepository.deleteAll();
        syncLogRepository.deleteAll();
        stationRepository.deleteAll();
        userRepository.deleteAll();

        for (RoleName rn : RoleName.values()) {
            roleRepository.findByName(rn).orElseGet(() -> roleRepository.save(new Role(rn, rn.name())));
        }
    }
}
