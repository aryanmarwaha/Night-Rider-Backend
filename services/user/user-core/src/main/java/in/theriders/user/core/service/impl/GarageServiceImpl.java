package in.theriders.user.core.service.impl;

import in.theriders.user.core.model.GarageFullException;
import in.theriders.user.core.model.InvalidProfileFieldException;
import in.theriders.user.core.model.VehicleCommand;
import in.theriders.user.core.model.VehicleNotFoundException;
import in.theriders.user.core.model.VehicleStyle;
import in.theriders.user.core.model.VehicleType;
import in.theriders.user.core.persistence.entity.VehicleEntity;
import in.theriders.user.core.persistence.repository.VehicleRepository;
import in.theriders.user.core.service.GarageService;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GarageServiceImpl implements GarageService {

    static final int MAX_VEHICLES = 10;
    private static final int MIN_YEAR = 1950;

    private final VehicleRepository vehicles;
    private final Clock clock;

    public GarageServiceImpl(VehicleRepository vehicles, Clock clock) {
        this.vehicles = vehicles;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<VehicleEntity> list(UUID userId) {
        return vehicles.findByUserIdOrderByPrimaryDescCreatedAtAsc(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VehicleEntity> primary(UUID userId) {
        return vehicles.findFirstByUserIdAndPrimaryTrue(userId);
    }

    @Override
    @Transactional
    public VehicleEntity add(UUID userId, VehicleCommand command) {
        long count = vehicles.countByUserId(userId);
        if (count >= MAX_VEHICLES) throw new GarageFullException(MAX_VEHICLES);
        if (command.type() == null) throw new InvalidProfileFieldException("type", "is required.");
        VehicleEntity vehicle = new VehicleEntity();
        vehicle.setUserId(userId);
        vehicle.setType(command.type());
        vehicle.setMake(required("make", command.make(), 40));
        vehicle.setModel(required("model", command.model(), 60));
        vehicle.setYear(year(command.year()));
        vehicle.setColour(optional("colour", command.colour(), 30));
        vehicle.setStyle(style(command.type(), command.style()));
        boolean primary = count == 0 || Boolean.TRUE.equals(command.primary());
        if (primary) clearPrimary(userId);
        vehicle.setPrimary(primary);
        return vehicles.save(vehicle);
    }

    @Override
    @Transactional
    public VehicleEntity update(UUID userId, UUID vehicleId, VehicleCommand command) {
        VehicleEntity vehicle = vehicles.findByIdAndUserId(vehicleId, userId).orElseThrow(VehicleNotFoundException::new);
        if (command.type() != null && command.type() != vehicle.getType()) {
            vehicle.setType(command.type());
            // A style of the old type no longer fits.
            if (command.style() == null && vehicle.getStyle() != null && vehicle.getStyle().type() != command.type()) {
                vehicle.setStyle(null);
            }
        }
        if (command.make() != null) vehicle.setMake(required("make", command.make(), 40));
        if (command.model() != null) vehicle.setModel(required("model", command.model(), 60));
        if (command.year() != null) vehicle.setYear(year(command.year()));
        if (command.colour() != null) vehicle.setColour(optional("colour", command.colour(), 30));
        if (command.style() != null) vehicle.setStyle(style(vehicle.getType(), command.style()));
        if (Boolean.TRUE.equals(command.primary()) && !vehicle.isPrimary()) {
            clearPrimary(userId);
            vehicle.setPrimary(true);
        }
        return vehicle;
    }

    @Override
    @Transactional
    public void remove(UUID userId, UUID vehicleId) {
        VehicleEntity vehicle = vehicles.findByIdAndUserId(vehicleId, userId).orElseThrow(VehicleNotFoundException::new);
        boolean wasPrimary = vehicle.isPrimary();
        vehicles.delete(vehicle);
        vehicles.flush();
        if (wasPrimary) {
            vehicles.findByUserIdOrderByPrimaryDescCreatedAtAsc(userId).stream().findFirst()
                    .ifPresent(next -> next.setPrimary(true));
        }
    }

    private void clearPrimary(UUID userId) {
        vehicles.findFirstByUserIdAndPrimaryTrue(userId).ifPresent(current -> current.setPrimary(false));
        vehicles.flush();
    }

    private Integer year(Integer year) {
        if (year == null) return null;
        int max = clock.instant().atZone(ZoneOffset.UTC).getYear() + 1;
        if (year < MIN_YEAR || year > max) {
            throw new InvalidProfileFieldException("year", "must be between " + MIN_YEAR + " and " + max + ".");
        }
        return year;
    }

    private static VehicleStyle style(VehicleType type, VehicleStyle style) {
        if (style == null) return null;
        if (style.type() != type) {
            throw new InvalidProfileFieldException("style", "does not match the bike type.");
        }
        return style;
    }

    private static String required(String field, String value, int max) {
        String trimmed = value == null ? "" : value.strip();
        if (trimmed.isEmpty()) throw new InvalidProfileFieldException(field, "is required.");
        if (trimmed.length() > max) throw new InvalidProfileFieldException(field, "must be at most " + max + " characters.");
        return trimmed;
    }

    private static String optional(String field, String value, int max) {
        String trimmed = value.strip();
        if (trimmed.length() > max) throw new InvalidProfileFieldException(field, "must be at most " + max + " characters.");
        return trimmed.isEmpty() ? null : trimmed;
    }
}
