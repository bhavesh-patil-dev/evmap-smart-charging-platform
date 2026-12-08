package com.evmap.scheduler;

import com.evmap.entity.ChargingConnector;
import com.evmap.entity.ConnectorAvailability;
import com.evmap.entity.enums.AvailabilityDataSource;
import com.evmap.entity.enums.AvailabilityStatus;
import com.evmap.repository.ConnectorAvailabilityRepository;
import com.evmap.service.AvailabilityEventPublisher;
import com.evmap.service.impl.AvailabilityServiceImpl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * Clearly labelled DEMO availability simulator.
 * Only touches records marked isDemo = true and isSimulated = true.
 */
@Component
@ConditionalOnProperty(name = "evmap.demo-simulation.enabled", havingValue = "true")
public class DemoAvailabilitySimulator {

    private static final Logger log = LoggerFactory.getLogger(DemoAvailabilitySimulator.class);
    private final ConnectorAvailabilityRepository availabilityRepository;
    private final AvailabilityEventPublisher eventPublisher;
    private final Random random = new Random();

    public DemoAvailabilitySimulator(ConnectorAvailabilityRepository availabilityRepository,
                                     AvailabilityEventPublisher eventPublisher) {
        this.availabilityRepository = availabilityRepository;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedDelay = 60000, initialDelay = 30000)
    @Transactional
    public void simulateDemoConnectorAvailability() {
        List<ConnectorAvailability> simulatedList = availabilityRepository.findBySimulatedTrue();
        if (simulatedList.isEmpty()) {
            return;
        }
        List<ConnectorAvailability> demoOnly = simulatedList.stream()
                .filter(av -> av.getConnector() != null
                        && av.getConnector().getStation() != null
                        && av.getConnector().getStation().isDemo())
                .toList();
        if (demoOnly.isEmpty()) {
            return;
        }

        ConnectorAvailability target = demoOnly.get(random.nextInt(demoOnly.size()));
        ChargingConnector connector = target.getConnector();
        int maxQty = connector.getQuantity() != null ? connector.getQuantity() : 1;

        int roll = random.nextInt(10);
        if (roll < 6) {
            target.setStatus(AvailabilityStatus.AVAILABLE);
            target.setAvailableUnits(1 + random.nextInt(maxQty));
        } else if (roll < 9) {
            target.setStatus(AvailabilityStatus.OCCUPIED);
            target.setAvailableUnits(0);
        } else {
            target.setStatus(AvailabilityStatus.MAINTENANCE);
            target.setAvailableUnits(0);
        }
        target.setDataSource(AvailabilityDataSource.DEMO_SIMULATION);
        target.setSimulated(true);
        target.setLastUpdated(LocalDateTime.now());
        ConnectorAvailability saved = availabilityRepository.save(target);

        eventPublisher.publish(AvailabilityServiceImpl.toDto(connector, saved));
        log.debug("Simulated DEMO availability update for connector {}", connector.getId());
    }
}
