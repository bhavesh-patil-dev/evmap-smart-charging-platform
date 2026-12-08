package com.evmap.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class GeoUtils {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private GeoUtils() {
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Math.round((EARTH_RADIUS_KM * c) * 100.0) / 100.0;
    }

    public static double haversineKm(double lat1, double lon1, BigDecimal lat2, BigDecimal lon2) {
        if (lat2 == null || lon2 == null) {
            return Double.MAX_VALUE;
        }
        return haversineKm(lat1, lon1, lat2.doubleValue(), lon2.doubleValue());
    }

    public static BoundingBox boundingBox(double lat, double lng, double radiusKm) {
        double latDelta = Math.toDegrees(radiusKm / EARTH_RADIUS_KM);
        double cosLat = Math.max(0.01, Math.cos(Math.toRadians(lat)));
        double lngDelta = Math.toDegrees(radiusKm / EARTH_RADIUS_KM / cosLat);

        BigDecimal minLat = BigDecimal.valueOf(Math.max(-90.0, lat - latDelta)).setScale(7, RoundingMode.HALF_UP);
        BigDecimal maxLat = BigDecimal.valueOf(Math.min(90.0, lat + latDelta)).setScale(7, RoundingMode.HALF_UP);
        BigDecimal minLng = BigDecimal.valueOf(Math.max(-180.0, lng - lngDelta)).setScale(7, RoundingMode.HALF_UP);
        BigDecimal maxLng = BigDecimal.valueOf(Math.min(180.0, lng + lngDelta)).setScale(7, RoundingMode.HALF_UP);
        return new BoundingBox(minLat, maxLat, minLng, maxLng);
    }

    public record BoundingBox(BigDecimal minLat, BigDecimal maxLat, BigDecimal minLng, BigDecimal maxLng) {
    }
}
