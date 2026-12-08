package com.evmap.integration.openchargemap;

import com.evmap.exception.ExternalServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;

@Component
public class OpenChargeMapClient {

    private static final Logger log = LoggerFactory.getLogger(OpenChargeMapClient.class);

    private final RestClient restClient;
    private final String baseUrl;
    private final String apiKey;
    private final String defaultCountryCode;

    public OpenChargeMapClient(
            @Value("${evmap.openchargemap.base-url:https://api.openchargemap.io/v3}") String baseUrl,
            @Value("${evmap.openchargemap.api-key:}") String apiKey,
            @Value("${evmap.openchargemap.default-country-code:IN}") String defaultCountryCode) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(8));
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.restClient = RestClient.builder().requestFactory(factory).build();
        this.baseUrl = baseUrl;
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.defaultCountryCode = defaultCountryCode;
    }

    public boolean isApiKeyConfigured() {
        return StringUtils.hasText(apiKey);
    }

    public JsonNode fetchStations(Double lat, Double lng, Double radiusKm, int maxResults) {
        if (!isApiKeyConfigured()) {
            throw new ExternalServiceException(
                    "Open Charge Map API key (OCM_API_KEY) is not configured. Configure OCM_API_KEY to import live external station data.");
        }

        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + "/poi")
                .queryParam("output", "json")
                .queryParam("countrycode", defaultCountryCode)
                .queryParam("maxresults", Math.min(Math.max(maxResults, 1), 250))
                .queryParam("compact", "false")
                .queryParam("verbose", "false");

        if (lat != null && lng != null) {
            builder.queryParam("latitude", lat)
                    .queryParam("longitude", lng)
                    .queryParam("distance", radiusKm != null ? radiusKm : 50.0)
                    .queryParam("distanceunit", "KM");
        }

        String uri = builder.toUriString();
        try {
            return restClient.get()
                    .uri(uri)
                    .header("X-API-Key", apiKey)
                    .header("User-Agent", "EVMap-India-Platform/1.0")
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        int code = res.getStatusCode().value();
                        if (code == 429) {
                            throw new ExternalServiceException("Open Charge Map API rate limit exceeded (HTTP 429). Please retry later.");
                        }
                        if (code == 401 || code == 403) {
                            throw new ExternalServiceException("Open Charge Map API key was rejected (HTTP " + code + ").");
                        }
                        throw new ExternalServiceException("Open Charge Map API returned HTTP " + code + ".");
                    })
                    .body(JsonNode.class);
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Open Charge Map request failed: {}", ex.getMessage());
            throw new ExternalServiceException("Unable to reach Open Charge Map API: " + ex.getMessage(), ex);
        }
    }
}
