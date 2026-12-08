package com.evmap;

import com.evmap.util.GeoUtils;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GeoUtilsTest {

    @Test
    void haversineCalculatesPuneToMumbaiDistanceAccurately() {
        // Pune (18.5204, 73.8567) to Mumbai (19.0760, 72.8777) ~ 118-122 km straight line
        double km = GeoUtils.haversineKm(18.5204, 73.8567, 19.0760, 72.8777);
        assertThat(km).isBetween(115.0, 125.0);
    }

    @Test
    void boundingBoxCoversRequestedRadius() {
        GeoUtils.BoundingBox box = GeoUtils.boundingBox(18.5204, 73.8567, 25.0);
        assertThat(box.minLat().doubleValue()).isLessThan(18.5204);
        assertThat(box.maxLat().doubleValue()).isGreaterThan(18.5204);
        assertThat(box.minLng().doubleValue()).isLessThan(73.8567);
        assertThat(box.maxLng().doubleValue()).isGreaterThan(73.8567);
    }
}
