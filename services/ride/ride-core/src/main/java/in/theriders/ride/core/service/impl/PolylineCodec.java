package in.theriders.ride.core.service.impl;

import java.util.ArrayList;
import java.util.List;

/** Decoder for Google's Encoded Polyline Algorithm Format (precision 1e-5). */
final class PolylineCodec {

    private PolylineCodec() {
    }

    /** Returns {lat, lng} pairs. Throws {@link IllegalArgumentException} for malformed input. */
    static List<double[]> decode(String encoded) {
        List<double[]> points = new ArrayList<>();
        int index = 0;
        int length = encoded.length();
        long lat = 0;
        long lng = 0;
        while (index < length) {
            int[] latResult = nextValue(encoded, index);
            index = latResult[1];
            if (index >= length) throw new IllegalArgumentException("Truncated polyline");
            int[] lngResult = nextValue(encoded, index);
            index = lngResult[1];
            lat += latResult[0];
            lng += lngResult[0];
            double pointLat = lat / 1e5;
            double pointLng = lng / 1e5;
            if (!Geo.validLatLng(pointLat, pointLng)) throw new IllegalArgumentException("Point out of range");
            points.add(new double[] {pointLat, pointLng});
        }
        return points;
    }

    /** Decodes one signed value starting at {@code index}; returns {value, nextIndex}. */
    private static int[] nextValue(String encoded, int index) {
        int result = 0;
        int shift = 0;
        int chunk;
        do {
            if (index >= encoded.length() || shift >= 30) throw new IllegalArgumentException("Malformed polyline");
            chunk = encoded.charAt(index++) - 63;
            if (chunk < 0 || chunk > 63) throw new IllegalArgumentException("Invalid polyline character");
            result |= (chunk & 0x1f) << shift;
            shift += 5;
        } while (chunk >= 0x20);
        int value = (result & 1) != 0 ? ~(result >> 1) : (result >> 1);
        return new int[] {value, index};
    }
}
