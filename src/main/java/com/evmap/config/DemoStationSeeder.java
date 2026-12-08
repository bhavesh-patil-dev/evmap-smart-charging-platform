package com.evmap.config;

import com.evmap.entity.*;
import com.evmap.entity.enums.*;
import com.evmap.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
@Order(2)
public class DemoStationSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoStationSeeder.class);

    private final ChargingStationRepository stationRepository;
    private final StationOperatorRepository operatorRepository;
    private final ChargingConnectorRepository connectorRepository;
    private final ConnectorAvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;

    @Value("${evmap.seed-demo-data:true}")
    private boolean seedDemoData;

    public DemoStationSeeder(ChargingStationRepository stationRepository,
                             StationOperatorRepository operatorRepository,
                             ChargingConnectorRepository connectorRepository,
                             ConnectorAvailabilityRepository availabilityRepository,
                             UserRepository userRepository) {
        this.stationRepository = stationRepository;
        this.operatorRepository = operatorRepository;
        this.connectorRepository = connectorRepository;
        this.availabilityRepository = availabilityRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedDemoData || stationRepository.count() > 0) {
            return;
        }

        User demoOwner = userRepository.findByEmailIgnoreCase("owner@evmap.demo").orElse(null);

        // 1. Pune
        seedDemoStation(
                "Hinjewadi Phase 2 Fast Hub [DEMO]",
                "EVMap Demo Network",
                demoOwner,
                "Plot 14, Rajiv Gandhi Infotech Park, Phase 2, Hinjewadi",
                "Hinjewadi", "Pune", "Maharashtra", "411057",
                "18.5912710", "73.7389090",
                "DEMO station for development testing. Simulated availability and pricing.",
                true, null, null,
                true, VerificationStatus.APPROVED, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("CCS2", ChargingType.DC, "60.00", 2, "18.50", true, AvailabilityStatus.AVAILABLE, 2),
                        new DemoConnectorSpec("Type 2", ChargingType.AC, "22.00", 2, "13.00", true, AvailabilityStatus.AVAILABLE, 1)
                )
        );

        seedDemoStation(
                "Koregaon Park EV Plaza [DEMO]",
                "EVMap Demo Network",
                demoOwner,
                "Lane 7, Near Osho Garden, Koregaon Park",
                "Koregaon Park", "Pune", "Maharashtra", "411001",
                "18.5362080", "73.8939750",
                "DEMO station for urban AC/DC charging simulation.",
                false, LocalTime.of(6, 0), LocalTime.of(23, 0),
                true, VerificationStatus.APPROVED, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("CCS2", ChargingType.DC, "50.00", 2, "19.00", true, AvailabilityStatus.OCCUPIED, 0),
                        new DemoConnectorSpec("Bharat AC-001", ChargingType.AC, "3.30", 3, "11.50", true, AvailabilityStatus.AVAILABLE, 2)
                )
        );

        // 2. Mumbai
        seedDemoStation(
                "Bandra Kurla Complex SuperHub [DEMO]",
                "MetroCharge Demo",
                demoOwner,
                "G Block, Near Jio World Drive, BKC",
                "Bandra Kurla Complex", "Mumbai", "Maharashtra", "400051",
                "19.0652800", "72.8686500",
                "DEMO high-speed DC plaza for Mumbai testing.",
                true, null, null,
                true, VerificationStatus.APPROVED, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("CCS2", ChargingType.DC, "120.00", 4, "21.00", true, AvailabilityStatus.AVAILABLE, 3),
                        new DemoConnectorSpec("CHAdeMO", ChargingType.DC, "50.00", 1, "20.00", false, AvailabilityStatus.AVAILABLE, 1)
                )
        );

        seedDemoStation(
                "Lower Parel Rapid Charge [DEMO]",
                "MetroCharge Demo",
                demoOwner,
                "Senapati Bapat Marg, Lower Parel West",
                "Lower Parel", "Mumbai", "Maharashtra", "400013",
                "19.0011200", "72.8286400",
                "DEMO station (walk-in only, reservation disabled for testing).",
                false, LocalTime.of(7, 0), LocalTime.of(22, 30),
                false, VerificationStatus.APPROVED, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("Type 2", ChargingType.AC, "22.00", 2, "14.50", false, AvailabilityStatus.AVAILABLE, 2)
                )
        );

        // 3. Nashik
        seedDemoStation(
                "Gangapur Road EV Point [DEMO]",
                "Sahyadri Demo EV",
                demoOwner,
                "Near College Road Junction, Gangapur Road",
                "Gangapur Road", "Nashik", "Maharashtra", "422005",
                "20.0063020", "73.7618120",
                "DEMO charging station for Nashik discovery & route testing.",
                true, null, null,
                true, VerificationStatus.APPROVED, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("CCS2", ChargingType.DC, "30.00", 2, "16.50", true, AvailabilityStatus.AVAILABLE, 2),
                        new DemoConnectorSpec("Type 2", ChargingType.AC, "7.40", 2, "12.00", true, AvailabilityStatus.AVAILABLE, 2)
                )
        );

        // 4. Nagpur
        seedDemoStation(
                "MIHAN Central EV Hub [DEMO]",
                "Vidarbha Demo Grid",
                demoOwner,
                "Central Facility Building, MIHAN SEZ, Wardha Road",
                "MIHAN", "Nagpur", "Maharashtra", "441108",
                "21.0574100", "79.0432800",
                "DEMO station for Nagpur corridor testing.",
                true, null, null,
                true, VerificationStatus.APPROVED, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("CCS2", ChargingType.DC, "60.00", 2, "17.50", true, AvailabilityStatus.AVAILABLE, 1),
                        new DemoConnectorSpec("Bharat DC-001", ChargingType.DC, "15.00", 2, "14.00", true, AvailabilityStatus.OCCUPIED, 0)
                )
        );

        // 5. Jalgaon
        seedDemoStation(
                "Ajanta Chowk Highway Charger [DEMO]",
                "Khandesh Demo EV",
                demoOwner,
                "NH-6 Service Lane, Ajanta Chowk",
                "Ajanta Chowk", "Jalgaon", "Maharashtra", "425001",
                "21.0076580", "75.5626040",
                "DEMO highway fast charging point in Jalgaon.",
                true, null, null,
                true, VerificationStatus.APPROVED, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("CCS2", ChargingType.DC, "50.00", 2, "18.00", true, AvailabilityStatus.AVAILABLE, 2)
                )
        );

        // 6. Chhatrapati Sambhajinagar (Aurangabad)
        seedDemoStation(
                "Cidco Jalna Road EV Hub [DEMO]",
                "Marathwada Demo Charge",
                demoOwner,
                "N-3 CIDCO, Opposite Prozone Link, Jalna Road",
                "CIDCO", "Chhatrapati Sambhajinagar", "Maharashtra", "431003",
                "19.8761650", "75.3433140",
                "DEMO station serving Aurangabad / Chhatrapati Sambhajinagar.",
                false, LocalTime.of(6, 0), LocalTime.of(23, 30),
                true, VerificationStatus.APPROVED, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("CCS2", ChargingType.DC, "60.00", 2, "17.90", true, AvailabilityStatus.AVAILABLE, 2),
                        new DemoConnectorSpec("Type 2", ChargingType.AC, "22.00", 2, "13.50", true, AvailabilityStatus.MAINTENANCE, 0)
                )
        );

        // 7. Sample Pending Owner Submission for Admin approval queue testing
        seedDemoStation(
                "Viman Nagar Solar Canopy [DEMO Pending]",
                "EVMap Demo Owner",
                demoOwner,
                "Symbiosis Road, Viman Nagar",
                "Viman Nagar", "Pune", "Maharashtra", "411014",
                "18.5679140", "73.9143430",
                "DEMO pending submission awaiting administrator review.",
                true, null, null,
                true, VerificationStatus.PENDING, OperationalStatus.ACTIVE,
                List.of(
                        new DemoConnectorSpec("CCS2", ChargingType.DC, "30.00", 2, "16.00", true, AvailabilityStatus.AVAILABLE, 2)
                )
        );

        log.info("Seeded clearly labelled DEMO EV charging stations across Pune, Mumbai, Nashik, Nagpur, Jalgaon, and Chhatrapati Sambhajinagar.");
    }

    private void seedDemoStation(String name, String operatorName, User owner,
                                 String address, String area, String city, String state, String postalCode,
                                 String lat, String lng, String description,
                                 boolean is24x7, LocalTime open, LocalTime close,
                                 boolean reservationSupported, VerificationStatus verificationStatus,
                                 OperationalStatus operationalStatus,
                                 List<DemoConnectorSpec> connectors) {
        StationOperator op = operatorRepository.findByNameIgnoreCase(operatorName)
                .orElseGet(() -> {
                    StationOperator sOp = new StationOperator();
                    sOp.setName(operatorName);
                    return operatorRepository.save(sOp);
                });

        ChargingStation station = new ChargingStation();
        station.setStationName(name);
        station.setOperator(op);
        station.setOperatorName(operatorName);
        station.setOwner(owner);
        station.setAddress(address);
        station.setArea(area);
        station.setCity(city);
        station.setState(state);
        station.setPostalCode(postalCode);
        station.setCountry("India");
        station.setLatitude(new BigDecimal(lat));
        station.setLongitude(new BigDecimal(lng));
        station.setDescription(description);
        station.setOpen24x7(is24x7);
        station.setOpeningTime(open);
        station.setClosingTime(close);
        station.setReservationSupported(reservationSupported);
        station.setVerificationStatus(verificationStatus);
        station.setOperationalStatus(operationalStatus);
        station.setSourceType(StationSourceType.DEMO);
        station.setExternalStationId("DEMO-" + city.toUpperCase().replaceAll("[^A-Z0-9]", "") + "-" + Math.abs(name.hashCode() % 10000));
        station.setDemo(true);
        station.setLastUpdated(LocalDateTime.now());

        ChargingStation saved = stationRepository.save(station);

        for (DemoConnectorSpec spec : connectors) {
            ChargingConnector c = new ChargingConnector();
            c.setStation(saved);
            c.setConnectorType(spec.connectorType());
            c.setChargingType(spec.chargingType());
            c.setPowerKw(new BigDecimal(spec.powerKw()));
            c.setQuantity(spec.quantity());
            c.setPricePerKwh(new BigDecimal(spec.pricePerKwh()));
            c.setReservationSupported(spec.reservationSupported() && reservationSupported);
            ChargingConnector savedConn = connectorRepository.save(c);

            ConnectorAvailability av = new ConnectorAvailability();
            av.setConnector(savedConn);
            av.setStatus(spec.status());
            av.setAvailableUnits(spec.availableUnits());
            av.setDataSource(AvailabilityDataSource.DEMO_SIMULATION);
            av.setSimulated(true);
            av.setLastUpdated(LocalDateTime.now());
            availabilityRepository.save(av);
        }
    }

    private record DemoConnectorSpec(
            String connectorType,
            ChargingType chargingType,
            String powerKw,
            int quantity,
            String pricePerKwh,
            boolean reservationSupported,
            AvailabilityStatus status,
            int availableUnits
    ) {
    }
}
