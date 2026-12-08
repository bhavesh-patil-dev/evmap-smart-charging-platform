package com.evmap.controller.web;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.station.StationDetailDto;
import com.evmap.dto.station.StationSearchFilter;
import com.evmap.dto.station.StationSummaryDto;
import com.evmap.entity.enums.OperationalStatus;
import com.evmap.entity.enums.VerificationStatus;
import com.evmap.repository.ChargingConnectorRepository;
import com.evmap.repository.ChargingStationRepository;
import com.evmap.repository.UserRepository;
import com.evmap.security.CustomUserDetails;
import com.evmap.security.SecurityUtils;
import com.evmap.service.StationQueryService;
import com.evmap.service.StationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PublicPageController {

    private final StationService stationService;
    private final StationQueryService stationQueryService;
    private final ChargingStationRepository stationRepository;
    private final ChargingConnectorRepository connectorRepository;
    private final UserRepository userRepository;

    public PublicPageController(StationService stationService,
                                StationQueryService stationQueryService,
                                ChargingStationRepository stationRepository,
                                ChargingConnectorRepository connectorRepository,
                                UserRepository userRepository) {
        this.stationService = stationService;
        this.stationQueryService = stationQueryService;
        this.stationRepository = stationRepository;
        this.connectorRepository = connectorRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/")
    public String home(Model model) {
        long verifiedStations = stationRepository.countByVerificationStatusAndOperationalStatus(
                VerificationStatus.APPROVED, OperationalStatus.ACTIVE);
        long totalConnectors = connectorRepository.count();
        long registeredUsers = userRepository.count();
        long cityCount = stationService.getApprovedCities().size();

        PagedResponse<StationSummaryDto> featured = stationService.getApprovedStations(0, 6, null, null);

        model.addAttribute("verifiedStationsCount", verifiedStations);
        model.addAttribute("totalConnectorsCount", totalConnectors);
        model.addAttribute("registeredUsersCount", registeredUsers);
        model.addAttribute("cityCount", cityCount);
        model.addAttribute("featuredStations", featured.getContent());
        return "index";
    }

    @GetMapping("/map")
    public String mapPage(@RequestParam(required = false) String query,
                          @RequestParam(required = false) Long stationId,
                          Model model) {
        model.addAttribute("initialQuery", query != null ? query : "");
        model.addAttribute("initialStationId", stationId);
        model.addAttribute("cities", stationService.getApprovedCities());
        return "map";
    }

    @GetMapping("/stations")
    public String stationsDirectory(@RequestParam(required = false) String query,
                                    @RequestParam(required = false) String city,
                                    @RequestParam(required = false) String chargingType,
                                    @RequestParam(required = false) String connectorType,
                                    @RequestParam(required = false) Boolean availableOnly,
                                    @RequestParam(defaultValue = "0") int page,
                                    Model model) {
        StationSearchFilter filter = new StationSearchFilter();
        filter.setQuery(query);
        filter.setCity(city);
        filter.setChargingType(chargingType);
        filter.setConnectorType(connectorType);
        filter.setAvailableOnly(availableOnly);
        filter.setPage(page);
        filter.setSize(12);
        filter.setSortBy("availability");

        PagedResponse<StationSummaryDto> results = stationQueryService.searchStations(filter);
        model.addAttribute("stationsPage", results);
        model.addAttribute("cities", stationService.getApprovedCities());
        model.addAttribute("filter", filter);
        return "stations";
    }

    @GetMapping("/stations/{id}")
    public String stationDetails(@PathVariable Long id,
                                 @RequestParam(required = false) Double lat,
                                 @RequestParam(required = false) Double lng,
                                 Model model) {
        Long userId = SecurityUtils.getCurrentUserDetails().map(CustomUserDetails::getId).orElse(null);
        StationDetailDto station = stationService.getStationDetail(id, userId, SecurityUtils.isAdmin(), lat, lng);
        model.addAttribute("station", station);
        return "station-details";
    }

    @GetMapping("/how-it-works")
    public String howItWorks() {
        return "how-it-works";
    }

    @GetMapping("/about")
    public String about() {
        return "about";
    }
}
