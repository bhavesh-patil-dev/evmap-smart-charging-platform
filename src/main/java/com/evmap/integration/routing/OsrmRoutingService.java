package com.evmap.integration.routing;

import com.evmap.dto.routing.RouteDto;
import com.evmap.util.GeoUtils;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class OsrmRoutingService {

    private static final Logger log = LoggerFactory.getLogger(OsrmRoutingService.class);
    private final RestClient restClient;
    private final String osrmBaseUrl;

    public OsrmRoutingService(@Value("${evmap.routing.osrm-base-url:https://router.project-osrm.org}") String osrmBaseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(4));
        factory.setReadTimeout(Duration.ofSeconds(6));
        this.restClient = RestClient.builder().requestFactory(factory).build();
        this.osrmBaseUrl = osrmBaseUrl;
    }

    public RouteDto getDrivingRoute(double fromLat, double fromLng, double toLat, double toLng) {
        String url = String.format("%s/route/v1/driving/%s,%s;%s,%s?overview=full&geometries=geojson",
                osrmBaseUrl, fromLng, fromLat, toLng, toLat);

        try {
            JsonNode root = restClient.get()
                    .uri(url)
                    .header("User-Agent", "EVMap-India-Platform/1.0")
                    .retrieve()
                    .body(JsonNode.class);

            if (root != null && "Ok".equalsIgnoreCase(root.path("code").asText())
                    && root.path("routes").isArray() && !root.path("routes").isEmpty()) {
                JsonNode routeNode = root.path("routes").get(0);
                double distMeters = routeNode.path("distance").asDouble();
                double durationSec = routeNode.path("duration").asDouble();

                List<double[]> coords = new ArrayList<>();
                JsonNode geoCoords = routeNode.path("geometry").path("coordinates");
                if (geoCoords.isArray()) {
                    for (JsonNode pt : geoCoords) {
                        if (pt.isArray() && pt.size() >= 2) {
                            // OSRM returns [lng, lat]; Leaflet uses [lat, lng]
                            coords.add(new double[]{pt.get(1).asDouble(), pt.get(0).asDouble()});
                        }
                    }
                }

                RouteDto dto = new RouteDto();
                dto.setDistanceKm(Math.round((distMeters / 1000.0) * 100.0) / 100.0);
                dto.setDurationMinutes(Math.max(1, (int) Math.round(durationSec / 60.0)));
                dto.setProvider("OSRM (OpenStreetMap)");
                dto.setFallback(false);
                dto.setCoordinates(coords);
                return dto;
            }
        } catch (Exception ex) {
            log.warn("OSRM routing unavailable, falling back to Haversine estimate: {}", ex.getMessage());
        }

        double directKm = GeoUtils.haversineKm(fromLat, fromLng, toLat, toLng);
        RouteDto fallback = new RouteDto();
        fallback.setDistanceKm(directKm);
        fallback.setDurationMinutes(Math.max(1, (int) Math.round((directKm / 35.0) * 60.0)));
        fallback.setProvider("Haversine Estimate (OSRM offline)");
        fallback.setFallback(true);
        fallback.setCoordinates(List.of(new double[]{fromLat, fromLng}, new double[]{toLat, toLng}));
        return fallback;
    }
}
