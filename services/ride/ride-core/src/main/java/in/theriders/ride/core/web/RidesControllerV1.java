package in.theriders.ride.core.web;

import in.theriders.media.api.model.UploadTicket;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.web.CurrentUser;
import in.theriders.ride.core.model.CoRiderView;
import in.theriders.ride.core.model.CreateRideCommand;
import in.theriders.ride.core.model.CreateRideResult;
import in.theriders.ride.core.model.MyRidesRole;
import in.theriders.ride.core.model.MyRidesWhen;
import in.theriders.ride.core.model.ParticipantView;
import in.theriders.ride.core.model.RideCountView;
import in.theriders.ride.core.model.RideErrors;
import in.theriders.ride.core.model.RideSearchCriteria;
import in.theriders.ride.core.model.RideStatsView;
import in.theriders.ride.core.model.RideSummaryView;
import in.theriders.ride.core.model.RideView;
import in.theriders.ride.core.model.UpdateRideCommand;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import in.theriders.ride.core.persistence.entity.RideDifficulty;
import in.theriders.ride.core.persistence.entity.RideStatus;
import in.theriders.ride.core.persistence.entity.VehicleType;
import in.theriders.ride.core.service.CoRiderService;
import in.theriders.ride.core.service.RideBookmarkService;
import in.theriders.ride.core.service.RideConversationService;
import in.theriders.ride.core.service.RideLifecycleService;
import in.theriders.ride.core.service.RideParticipantService;
import in.theriders.ride.core.service.RideService;
import in.theriders.ride.core.service.RideStatsService;
import in.theriders.ride.core.web.dto.AddRideImageRequest;
import in.theriders.ride.core.web.dto.ConversationLinkRequest;
import in.theriders.ride.core.web.dto.CreateRideRequest;
import in.theriders.ride.core.web.dto.ReorderImagesRequest;
import in.theriders.ride.core.web.dto.RideUploadUrlRequest;
import in.theriders.ride.core.web.dto.RouteRequest;
import in.theriders.ride.core.web.dto.UpdateRideRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Rides: CRUD, route, images, lifecycle, participants, bookmarks and chat link. {@code GET /rides} and
 * {@code GET /rides/{id}} are public (guests get no viewer fields); everything else needs an access token.
 */
@RestController
@RequestMapping("/api/v1/rides")
public class RidesControllerV1 {

    private final RideService rides;
    private final RideLifecycleService lifecycle;
    private final RideParticipantService participants;
    private final RideConversationService conversations;
    private final RideBookmarkService bookmarks;
    private final CoRiderService coRiders;
    private final RideStatsService stats;

    public RidesControllerV1(RideService rides,
                             RideLifecycleService lifecycle,
                             RideParticipantService participants,
                             RideConversationService conversations,
                             RideBookmarkService bookmarks,
                             CoRiderService coRiders,
                             RideStatsService stats) {
        this.coRiders = coRiders;
        this.stats = stats;
        this.rides = rides;
        this.lifecycle = lifecycle;
        this.participants = participants;
        this.conversations = conversations;
        this.bookmarks = bookmarks;
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.status(HttpStatus.OK).body("hello world");
    }

    // ---------------------------------------------------------------- rides

    /**
     * Send an {@code Idempotency-Key} (the app uses its draft id) so a retried publish can't create the ride twice:
     * a repeat returns the existing ride with 200 instead of 201.
     */
    @PostMapping
    public ResponseEntity<RideView> create(@AuthenticationPrincipal Jwt jwt,
                                           @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
                                           @Valid @RequestBody CreateRideRequest request) {
        CreateRideResult result = rides.create(CurrentUser.id(jwt), idempotencyKey, new CreateRideCommand(
                request.title(),
                request.description(),
                request.vehicleType(),
                request.difficulty(),
                request.visibility(),
                request.joinPolicy(),
                request.startsAt(),
                request.timeZone(),
                request.estimatedDurationMinutes(),
                request.maxParticipants(),
                request.route().toInput(),
                request.conversation() == null ? null : request.conversation().toCommand()));
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.ride());
    }

    /**
     * Public discovery and search (guests allowed). {@code near} is "lat,lng". {@code q} matches every word against
     * the title, description and waypoint names; {@code difficulty} may repeat.
     */
    @GetMapping
    public CursorPage<RideSummaryView> search(@AuthenticationPrincipal Jwt jwt,
                                       @RequestParam(required = false) String near,
                                       @RequestParam(required = false) Double radiusKm,
                                       @RequestParam(required = false) Instant from,
                                       @RequestParam(required = false) Instant to,
                                       @RequestParam(required = false) VehicleType vehicleType,
                                       @RequestParam(required = false) RideStatus status,
                                       @RequestParam(required = false) UUID conversationId,
                                       @RequestParam(required = false) UUID organizerId,
                                       @RequestParam(required = false) String q,
                                       @RequestParam(required = false) Integer minKm,
                                       @RequestParam(required = false) Integer maxKm,
                                       @RequestParam(required = false) Integer minDurationMin,
                                       @RequestParam(required = false) Integer maxDurationMin,
                                       @RequestParam(required = false) List<RideDifficulty> difficulty,
                                       @RequestParam(required = false) Boolean hasSpots,
                                       @RequestParam(required = false) String cursor,
                                       @RequestParam(required = false) Integer limit) {
        double[] point = parseNear(near);
        return rides.search(CurrentUser.optionalId(jwt).orElse(null), new RideSearchCriteria(
                point == null ? null : point[0],
                point == null ? null : point[1],
                radiusKm, from, to, vehicleType, status, conversationId, organizerId,
                q, minKm, maxKm, minDurationMin, maxDurationMin, difficulty, hasSpots, cursor, limit));
    }

    /** How many rides the same search returns (for "Show N rides"); capped. Guests allowed. */
    @GetMapping("/count")
    public RideCountView count(@AuthenticationPrincipal Jwt jwt,
                               @RequestParam(required = false) String near,
                               @RequestParam(required = false) Double radiusKm,
                               @RequestParam(required = false) Instant from,
                               @RequestParam(required = false) Instant to,
                               @RequestParam(required = false) VehicleType vehicleType,
                               @RequestParam(required = false) RideStatus status,
                               @RequestParam(required = false) UUID organizerId,
                               @RequestParam(required = false) String q,
                               @RequestParam(required = false) Integer minKm,
                               @RequestParam(required = false) Integer maxKm,
                               @RequestParam(required = false) Integer minDurationMin,
                               @RequestParam(required = false) Integer maxDurationMin,
                               @RequestParam(required = false) List<RideDifficulty> difficulty,
                               @RequestParam(required = false) Boolean hasSpots) {
        double[] point = parseNear(near);
        return rides.count(CurrentUser.optionalId(jwt).orElse(null), new RideSearchCriteria(
                point == null ? null : point[0],
                point == null ? null : point[1],
                radiusKm, from, to, vehicleType, status, null, organizerId,
                q, minKm, maxKm, minDurationMin, maxDurationMin, difficulty, hasSpots, null, null));
    }

    @GetMapping("/mine")
    public CursorPage<RideSummaryView> mine(@AuthenticationPrincipal Jwt jwt,
                                     @RequestParam(required = false) MyRidesRole role,
                                     @RequestParam(required = false) MyRidesWhen when,
                                     @RequestParam(required = false) String cursor,
                                     @RequestParam(required = false) Integer limit) {
        return rides.mine(CurrentUser.id(jwt), role, when, cursor, limit);
    }

    /**
     * Riders you've ridden with (most recent shared ride first): suggestions for adding chat members. With
     * {@code conversationId} you must be a member, and its members are left out.
     */
    @GetMapping("/co-riders")
    public List<CoRiderView> coRiders(@AuthenticationPrincipal Jwt jwt,
                                      @RequestParam(required = false) UUID conversationId,
                                      @RequestParam(required = false, defaultValue = "20") int limit) {
        return coRiders.coRiders(CurrentUser.id(jwt), conversationId, limit);
    }

    /** Profile stats: yours by default, or another rider's with {@code userId} (adds {@code ridesTogether}). */
    @GetMapping("/stats")
    public RideStatsView stats(@AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) UUID userId) {
        UUID me = CurrentUser.id(jwt);
        return stats.stats(me, userId != null ? userId : me);
    }

    @GetMapping("/bookmarked")
    public CursorPage<RideSummaryView> bookmarked(@AuthenticationPrincipal Jwt jwt,
                                                  @RequestParam(required = false) String cursor,
                                                  @RequestParam(required = false) Integer limit) {
        return bookmarks.list(CurrentUser.id(jwt), cursor, limit);
    }

    /** Public (guests allowed). */
    @GetMapping("/{rideId}")
    public RideView get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        return rides.get(CurrentUser.optionalId(jwt).orElse(null), rideId);
    }

    @PutMapping("/{rideId}/bookmark")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void bookmark(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        bookmarks.bookmark(CurrentUser.id(jwt), rideId);
    }

    @DeleteMapping("/{rideId}/bookmark")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeBookmark(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        bookmarks.removeBookmark(CurrentUser.id(jwt), rideId);
    }

    @PatchMapping("/{rideId}")
    public RideView update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId,
                           @Valid @RequestBody UpdateRideRequest request) {
        return rides.update(CurrentUser.id(jwt), rideId, new UpdateRideCommand(
                request.title(),
                request.description(),
                request.vehicleType(),
                request.difficulty(),
                request.visibility(),
                request.joinPolicy(),
                request.startsAt(),
                request.timeZone(),
                request.estimatedDurationMinutes(),
                request.maxParticipants()));
    }

    /** Cancels the ride (soft delete). */
    @DeleteMapping("/{rideId}")
    public RideView cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        return lifecycle.cancel(CurrentUser.id(jwt), rideId);
    }

    @PostMapping("/{rideId}/start")
    public RideView start(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        return lifecycle.start(CurrentUser.id(jwt), rideId);
    }

    @PostMapping("/{rideId}/complete")
    public RideView complete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        return lifecycle.complete(CurrentUser.id(jwt), rideId);
    }

    @PutMapping("/{rideId}/route")
    public RideView replaceRoute(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId,
                                 @Valid @RequestBody RouteRequest request) {
        return rides.replaceRoute(CurrentUser.id(jwt), rideId, request.toInput());
    }

    // ---------------------------------------------------------------- images

    @PostMapping("/{rideId}/images/upload-url")
    public UploadTicket imageUploadUrl(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId,
                                       @Valid @RequestBody RideUploadUrlRequest request) {
        return rides.createImageUpload(CurrentUser.id(jwt), rideId, request.contentType(), request.sizeBytes());
    }

    @PostMapping("/{rideId}/images")
    public RideView addImage(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId,
                             @Valid @RequestBody AddRideImageRequest request) {
        return rides.addImage(CurrentUser.id(jwt), rideId, request.mediaKey(), request.width(), request.height());
    }

    @PutMapping("/{rideId}/images/order")
    public RideView reorderImages(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId,
                                  @Valid @RequestBody ReorderImagesRequest request) {
        return rides.reorderImages(CurrentUser.id(jwt), rideId, request.imageIds());
    }

    @DeleteMapping("/{rideId}/images/{imageId}")
    public RideView deleteImage(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId, @PathVariable UUID imageId) {
        return rides.deleteImage(CurrentUser.id(jwt), rideId, imageId);
    }

    // ---------------------------------------------------------------- participants

    @PostMapping("/{rideId}/join")
    public RideView join(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        return participants.join(CurrentUser.id(jwt), rideId);
    }

    @PostMapping("/{rideId}/leave")
    public RideView leave(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        return participants.leave(CurrentUser.id(jwt), rideId);
    }

    @GetMapping("/{rideId}/participants")
    public CursorPage<ParticipantView> participants(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId,
                                                    @RequestParam(required = false) ParticipantStatus status,
                                                    @RequestParam(required = false) String cursor,
                                                    @RequestParam(required = false) Integer limit) {
        return participants.list(CurrentUser.id(jwt), rideId, status, cursor, limit);
    }

    @PostMapping("/{rideId}/participants/{userId}/approve")
    public ParticipantView approve(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId, @PathVariable UUID userId) {
        return participants.approve(CurrentUser.id(jwt), rideId, userId);
    }

    @PostMapping("/{rideId}/participants/{userId}/reject")
    public ParticipantView reject(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId, @PathVariable UUID userId) {
        return participants.reject(CurrentUser.id(jwt), rideId, userId);
    }

    @DeleteMapping("/{rideId}/participants/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeParticipant(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId, @PathVariable UUID userId) {
        participants.remove(CurrentUser.id(jwt), rideId, userId);
    }

    // ---------------------------------------------------------------- conversation link

    @PutMapping("/{rideId}/conversation")
    public RideView linkConversation(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId,
                                     @Valid @RequestBody ConversationLinkRequest request) {
        return conversations.link(CurrentUser.id(jwt), rideId, request.toCommand());
    }

    @DeleteMapping("/{rideId}/conversation")
    public RideView unlinkConversation(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID rideId) {
        return conversations.unlink(CurrentUser.id(jwt), rideId);
    }

    private static double[] parseNear(String near) {
        if (near == null || near.isBlank()) return null;
        String[] parts = near.split(",");
        try {
            if (parts.length != 2) throw new NumberFormatException();
            return new double[] {Double.parseDouble(parts[0].trim()), Double.parseDouble(parts[1].trim())};
        } catch (NumberFormatException ex) {
            throw new RideErrors.InvalidSearchException("near must be \"lat,lng\".");
        }
    }
}
