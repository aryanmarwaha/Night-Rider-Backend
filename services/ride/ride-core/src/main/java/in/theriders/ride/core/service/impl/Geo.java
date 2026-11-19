package in.theriders.ride.core.service.impl;

/** Small geodesy helpers (spherical Earth). */
final class Geo {

    static final double EARTH_RADIUS_METERS = 6_371_008.8;
    static final double KM_PER_DEGREE_LAT = 111.32;

    private Geo() {
    }

    /** Great-circle distance in meters. */
    static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    static boolean validLatLng(double lat, double lng) {
        return lat >= -90 && lat <= 90 && lng >= -180 && lng <= 180 && Double.isFinite(lat) && Double.isFinite(lng);
    }
}
