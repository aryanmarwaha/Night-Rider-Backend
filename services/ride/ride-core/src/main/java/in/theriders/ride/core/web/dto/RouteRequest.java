package in.theriders.ride.core.web.dto;

import in.theriders.ride.core.model.RouteInput;
import in.theriders.ride.core.model.WaypointInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Google encoded polyline (precision 5) plus START, optional STOPs, END. */
public record RouteRequest(
        @NotBlank @Size(max = 100_000) String encodedPolyline,
        @PositiveOrZero Integer distanceMeters,
        @PositiveOrZero Integer durationSeconds,
        @NotNull @Size(min = 2, max = 25) List<@NotNull @Valid WaypointRequest> waypoints) {

    public RouteInput toInput() {
        return new RouteInput(encodedPolyline, distanceMeters, durationSeconds, waypoints.stream()
                .map(w -> new WaypointInput(w.kind(), w.lat(), w.lng(), w.name(), w.placeId()))
                .toList());
    }
}
