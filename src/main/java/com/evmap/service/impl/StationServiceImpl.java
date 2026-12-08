package com.evmap.service.impl;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.station.*;
import com.evmap.entity.*;
import com.evmap.entity.enums.*;
import com.evmap.exception.BadRequestException;
import com.evmap.exception.ResourceNotFoundException;
import com.evmap.exception.UnauthorizedActionException;
import com.evmap.mapper.StationMapper;
import com.evmap.repository.*;
import com.evmap.service.FileStorageService;
import com.evmap.service.StationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StationServiceImpl implements StationService {

    private final ChargingStationRepository stationRepository;
    private final ChargingConnectorRepository connectorRepository;
    private final ConnectorAvailabilityRepository availabilityRepository;
    private final StationOperatorRepository operatorRepository;
    private final StationImageRepository imageRepository;
    private final FavouriteStationRepository favouriteRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final FileStorageService fileStorageService;
    private final StationMapper stationMapper;

    public StationServiceImpl(ChargingStationRepository stationRepository,
                              ChargingConnectorRepository connectorRepository,
                              ConnectorAvailabilityRepository availabilityRepository,
                              StationOperatorRepository operatorRepository,
                              StationImageRepository imageRepository,
                              FavouriteStationRepository favouriteRepository,
                              UserRepository userRepository,
                              NotificationRepository notificationRepository,
                              FileStorageService fileStorageService,
                              StationMapper stationMapper) {
        this.stationRepository = stationRepository;
        this.connectorRepository = connectorRepository;
        this.availabilityRepository = availabilityRepository;
        this.operatorRepository = operatorRepository;
        this.imageRepository = imageRepository;
        this.favouriteRepository = favouriteRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.fileStorageService = fileStorageService;
        this.stationMapper = stationMapper;
    }

    @Override
    @Transactional
    public StationDetailDto createOwnerStation(Long ownerId, StationSaveRequest request) {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner account not found."));

        ChargingStation station = new ChargingStation();
        applyStationFields(station, request);
        station.setOwner(owner);
        station.setSourceType(owner.getRole().getName() == RoleName.ADMIN ? StationSourceType.ADMIN : StationSourceType.OWNER);
        station.setVerificationStatus(owner.getRole().getName() == RoleName.ADMIN
                ? VerificationStatus.APPROVED : VerificationStatus.PENDING);
        station.setDemo(false);

        ChargingStation saved = stationRepository.save(station);

        if (request.getConnectors() != null && !request.getConnectors().isEmpty()) {
            for (ConnectorRequest cr : request.getConnectors()) {
                createConnectorInternal(saved, cr, owner);
            }
        }

        ChargingStation reloaded = stationRepository.findById(saved.getId()).orElse(saved);
        return stationMapper.toDetailDto(reloaded, null, null, false);
    }

    @Override
    @Transactional
    public StationDetailDto updateOwnerStation(Long actorUserId, boolean isAdmin, Long stationId, StationSaveRequest request) {
        ChargingStation station = getStationAndVerifyAccess(actorUserId, isAdmin, stationId);
        applyStationFields(station, request);
        if (request.getOperationalStatus() != null && !request.getOperationalStatus().isBlank()) {
            station.setOperationalStatus(parseOperationalStatus(request.getOperationalStatus()));
        }
        ChargingStation saved = stationRepository.save(station);
        return stationMapper.toDetailDto(saved, null, null, false);
    }

    @Override
    @Transactional
    public ConnectorDto addConnector(Long actorUserId, boolean isAdmin, Long stationId, ConnectorRequest request) {
        ChargingStation station = getStationAndVerifyAccess(actorUserId, isAdmin, stationId);
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        ChargingConnector connector = createConnectorInternal(station, request, actor);
        return stationMapper.toConnectorDto(connector);
    }

    @Override
    @Transactional
    public StationImageDto uploadStationImage(Long actorUserId, boolean isAdmin, Long stationId,
                                              MultipartFile file, String caption, boolean primary) {
        ChargingStation station = getStationAndVerifyAccess(actorUserId, isAdmin, stationId);
        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        String imageUrl = fileStorageService.storeStationImage(file);
        if (primary) {
            for (StationImage existing : station.getImages()) {
                existing.setPrimary(false);
            }
        }
        StationImage img = new StationImage();
        img.setStation(station);
        img.setImageUrl(imageUrl);
        img.setCaption(caption != null ? caption.trim() : null);
        img.setPrimary(primary || station.getImages().isEmpty());
        img.setUploadedBy(actor);
        StationImage saved = imageRepository.save(img);

        StationImageDto dto = new StationImageDto();
        dto.setId(saved.getId());
        dto.setImageUrl(saved.getImageUrl());
        dto.setCaption(saved.getCaption());
        dto.setPrimary(saved.isPrimary());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StationSummaryDto> getOwnerStations(Long ownerId) {
        return stationRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(s -> stationMapper.toSummaryDto(s, null, null))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public StationDetailDto getStationDetail(Long stationId, Long currentUserId, boolean isAdmin, Double userLat, Double userLng) {
        ChargingStation station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found."));

        boolean isOwner = currentUserId != null && station.getOwner() != null
                && station.getOwner().getId().equals(currentUserId);
        if (station.getVerificationStatus() != VerificationStatus.APPROVED && !isAdmin && !isOwner) {
            throw new ResourceNotFoundException("Charging station not found or pending verification.");
        }

        boolean fav = currentUserId != null && favouriteRepository.existsByUserIdAndStationId(currentUserId, stationId);
        return stationMapper.toDetailDto(station, userLat, userLng, fav);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConnectorDto> getStationConnectors(Long stationId) {
        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException("Charging station not found.");
        }
        return connectorRepository.findByStationIdOrderByIdAsc(stationId).stream()
                .map(stationMapper::toConnectorDto)
                .toList();
    }

    @Override
    @Transactional
    public StationDetailDto approveStation(Long stationId, Long adminId) {
        ChargingStation station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found."));
        station.setVerificationStatus(VerificationStatus.APPROVED);
        station.setRejectionReason(null);
        station.setLastUpdated(LocalDateTime.now());
        ChargingStation saved = stationRepository.save(station);

        if (saved.getOwner() != null) {
            notifyUser(saved.getOwner(), "Station Approved",
                    "Your charging station '" + saved.getStationName() + "' has been approved and is now live on EVMap.",
                    "SUCCESS");
        }
        return stationMapper.toDetailDto(saved, null, null, false);
    }

    @Override
    @Transactional
    public StationDetailDto rejectStation(Long stationId, Long adminId, String reason) {
        ChargingStation station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found."));
        station.setVerificationStatus(VerificationStatus.REJECTED);
        station.setRejectionReason(reason != null && !reason.isBlank() ? reason.trim() : "Rejected by administrator.");
        station.setLastUpdated(LocalDateTime.now());
        ChargingStation saved = stationRepository.save(station);

        if (saved.getOwner() != null) {
            notifyUser(saved.getOwner(), "Station Submission Rejected",
                    "Your station '" + saved.getStationName() + "' was rejected: " + saved.getRejectionReason(),
                    "WARNING");
        }
        return stationMapper.toDetailDto(saved, null, null, false);
    }

    @Override
    @Transactional
    public StationDetailDto updateOperationalStatus(Long actorUserId, boolean isAdmin, Long stationId, String status) {
        ChargingStation station = getStationAndVerifyAccess(actorUserId, isAdmin, stationId);
        station.setOperationalStatus(parseOperationalStatus(status));
        station.setLastUpdated(LocalDateTime.now());
        return stationMapper.toDetailDto(stationRepository.save(station), null, null, false);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StationSummaryDto> getPendingStations(int page, int size) {
        Page<ChargingStation> p = stationRepository.findByVerificationStatus(
                VerificationStatus.PENDING,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.ASC, "createdAt")));
        return PagedResponse.from(p.map(s -> stationMapper.toSummaryDto(s, null, null)));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StationSummaryDto> getApprovedStations(int page, int size, Double userLat, Double userLng) {
        Page<ChargingStation> p = stationRepository.findByVerificationStatus(
                VerificationStatus.APPROVED,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "lastUpdated")));
        return PagedResponse.from(p.map(s -> stationMapper.toSummaryDto(s, userLat, userLng)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getApprovedCities() {
        return stationRepository.findDistinctApprovedCities();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getApprovedStates() {
        return stationRepository.findDistinctApprovedStates();
    }

    private ChargingStation getStationAndVerifyAccess(Long actorUserId, boolean isAdmin, Long stationId) {
        ChargingStation station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found."));
        if (!isAdmin) {
            if (station.getOwner() == null || !station.getOwner().getId().equals(actorUserId)) {
                throw new UnauthorizedActionException("You are not authorized to modify this charging station.");
            }
        }
        return station;
    }

    private void applyStationFields(ChargingStation station, StationSaveRequest req) {
        station.setStationName(req.getStationName().trim());
        String opName = req.getOperatorName() != null && !req.getOperatorName().isBlank()
                ? req.getOperatorName().trim() : "Independent Operator";
        station.setOperatorName(opName);
        StationOperator operator = operatorRepository.findByNameIgnoreCase(opName)
                .orElseGet(() -> {
                    StationOperator op = new StationOperator();
                    op.setName(opName);
                    return operatorRepository.save(op);
                });
        station.setOperator(operator);

        station.setAddress(req.getAddress().trim());
        station.setArea(req.getArea() != null ? req.getArea().trim() : null);
        station.setCity(req.getCity().trim());
        station.setState(req.getState().trim());
        station.setPostalCode(req.getPostalCode() != null ? req.getPostalCode().trim() : null);
        station.setCountry("India");
        station.setLatitude(req.getLatitude());
        station.setLongitude(req.getLongitude());
        station.setDescription(req.getDescription() != null ? req.getDescription().trim() : null);
        station.setContactPhone(req.getContactPhone() != null ? req.getContactPhone().trim() : null);
        station.setContactEmail(req.getContactEmail() != null ? req.getContactEmail().trim() : null);
        station.setOpeningTime(req.getOpeningTime());
        station.setClosingTime(req.getClosingTime());
        station.setOpen24x7(req.isOpen24x7());
        station.setReservationSupported(req.isReservationSupported());
        station.setLastUpdated(LocalDateTime.now());
    }

    private ChargingConnector createConnectorInternal(ChargingStation station, ConnectorRequest cr, User actor) {
        ChargingConnector connector = new ChargingConnector();
        connector.setStation(station);
        connector.setConnectorType(cr.getConnectorType().trim());
        connector.setChargingType(ChargingType.valueOf(cr.getChargingType().trim().toUpperCase()));
        connector.setPowerKw(cr.getPowerKw());
        connector.setQuantity(cr.getQuantity());
        connector.setPricePerKwh(cr.getPricePerKwh());
        connector.setReservationSupported(cr.isReservationSupported() && station.isReservationSupported());
        ChargingConnector saved = connectorRepository.save(connector);

        AvailabilityStatus status = AvailabilityStatus.UNKNOWN;
        if (cr.getInitialStatus() != null && !cr.getInitialStatus().isBlank()) {
            try {
                status = AvailabilityStatus.valueOf(cr.getInitialStatus().trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid availability status: " + cr.getInitialStatus());
            }
        }

        ConnectorAvailability av = new ConnectorAvailability();
        av.setConnector(saved);
        av.setStatus(status);
        av.setAvailableUnits(status == AvailabilityStatus.AVAILABLE ? saved.getQuantity() : 0);
        av.setDataSource(actor.getRole().getName() == RoleName.ADMIN
                ? AvailabilityDataSource.ADMIN : AvailabilityDataSource.OWNER);
        av.setSimulated(false);
        av.setUpdatedBy(actor);
        av.setLastUpdated(LocalDateTime.now());
        availabilityRepository.save(av);

        saved.setAvailability(av);
        station.getConnectors().add(saved);
        return saved;
    }

    private OperationalStatus parseOperationalStatus(String status) {
        try {
            return OperationalStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid operational status. Allowed: ACTIVE, INACTIVE, TEMPORARILY_CLOSED");
        }
    }

    private void notifyUser(User user, String title, String message, String type) {
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setNotificationType(type);
        notificationRepository.save(n);
    }
}
