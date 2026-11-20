package in.theriders.user.core.web;

import in.theriders.platform.web.CurrentUser;
import in.theriders.user.core.model.VehicleCommand;
import in.theriders.user.core.service.GarageService;
import in.theriders.user.core.web.dto.VehicleRequest;
import in.theriders.user.core.web.dto.VehicleResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in rider's garage. Primary bike first. */
@RestController
@RequestMapping("/api/v1/users/me/vehicles")
public class GarageControllerV1 {

    private final GarageService garage;

    public GarageControllerV1(GarageService garage) {
        this.garage = garage;
    }

    @GetMapping
    public List<VehicleResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return garage.list(CurrentUser.id(jwt)).stream().map(VehicleResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse add(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody VehicleRequest request) {
        return VehicleResponse.from(garage.add(CurrentUser.id(jwt), command(request)));
    }

    @PatchMapping("/{vehicleId}")
    public VehicleResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID vehicleId,
                                  @Valid @RequestBody VehicleRequest request) {
        return VehicleResponse.from(garage.update(CurrentUser.id(jwt), vehicleId, command(request)));
    }

    @DeleteMapping("/{vehicleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID vehicleId) {
        garage.remove(CurrentUser.id(jwt), vehicleId);
    }

    private static VehicleCommand command(VehicleRequest request) {
        return new VehicleCommand(request.type(), request.make(), request.model(), request.year(), request.colour(),
                request.style(), request.primary());
    }
}
