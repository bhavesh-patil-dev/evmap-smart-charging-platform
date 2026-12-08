package com.evmap.controller.api;

import com.evmap.dto.ApiResponse;
import com.evmap.dto.routing.RouteDto;
import com.evmap.integration.routing.OsrmRoutingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/routing")
public class RoutingApiController {

    private final OsrmRoutingService osrmRoutingService;

    public RoutingApiController(OsrmRoutingService osrmRoutingService) {
        this.osrmRoutingService = osrmRoutingService;
    }

    @GetMapping("/route")
    public ResponseEntity<ApiResponse<RouteDto>> getRoute(
            @RequestParam double fromLat,
            @RequestParam double fromLng,
            @RequestParam double toLat,
            @RequestParam double toLng) {
        return ResponseEntity.ok(ApiResponse.ok(osrmRoutingService.getDrivingRoute(fromLat, fromLng, toLat, toLng)));
    }
}
