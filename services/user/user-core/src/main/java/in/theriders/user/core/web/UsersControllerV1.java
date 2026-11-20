package in.theriders.user.core.web;

import in.theriders.media.api.model.UploadTicket;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.user.core.model.UpdateProfileCommand;
import in.theriders.user.core.model.UsernameCheck;
import in.theriders.user.core.service.GarageService;
import in.theriders.user.core.service.UserProfileService;
import in.theriders.user.core.web.dto.PublicUserProfileResponse;
import in.theriders.user.core.web.dto.UpdateUserProfileRequest;
import in.theriders.user.core.web.dto.UploadUrlRequest;
import in.theriders.user.core.web.dto.UserProfileResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Profile endpoints. All require a valid access token; the caller is identified by the
 * internal user UUID in the token's {@code sub} claim. There is intentionally no public "create user" endpoint:
 * accounts are created only through the identity sign-in flows.
 */
@RestController
@RequestMapping("/api/v1/users")
public class UsersControllerV1 {

    private final UserProfileService profiles;
    private final GarageService garage;
    private final MediaStorageService media;

    public UsersControllerV1(UserProfileService profiles, GarageService garage, MediaStorageService media) {
        this.profiles = profiles;
        this.garage = garage;
        this.media = media;
    }

    @GetMapping("/me")
    public UserProfileResponse getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return UserProfileResponse.from(profiles.getOwnProfile(userId(jwt)), media);
    }

    @PatchMapping("/me")
    public UserProfileResponse updateCurrentUser(
            @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateUserProfileRequest request) {
        UpdateProfileCommand command = new UpdateProfileCommand(
                request.displayName(), request.firstName(), request.middleName(), request.lastName(),
                request.username(), request.bio(), request.homeCity(), request.avatarKey(), request.coverKey());
        return UserProfileResponse.from(profiles.updateOwnProfile(userId(jwt), command), media);
    }

    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        profiles.deactivate(userId(jwt));
    }

    /** As-you-type check for Edit profile: {@code { available, reason? }} with reason INVALID, RESERVED or TAKEN. */
    @GetMapping("/username-available")
    public UsernameCheck usernameAvailable(@AuthenticationPrincipal Jwt jwt, @RequestParam("u") String username) {
        return profiles.checkUsername(userId(jwt), username);
    }

    @PostMapping("/me/avatar/upload-url")
    public UploadTicket avatarUploadUrl(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UploadUrlRequest request) {
        return profiles.createAvatarUpload(userId(jwt), request.contentType(), request.sizeBytes());
    }

    @PostMapping("/me/cover/upload-url")
    public UploadTicket coverUploadUrl(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UploadUrlRequest request) {
        return profiles.createCoverUpload(userId(jwt), request.contentType(), request.sizeBytes());
    }

    @DeleteMapping("/me/avatar")
    public UserProfileResponse removeAvatar(@AuthenticationPrincipal Jwt jwt) {
        return UserProfileResponse.from(profiles.removeAvatar(userId(jwt)), media);
    }

    @DeleteMapping("/me/cover")
    public UserProfileResponse removeCover(@AuthenticationPrincipal Jwt jwt) {
        return UserProfileResponse.from(profiles.removeCover(userId(jwt)), media);
    }

    /** Riders by name (for adding chat members). Needs at least 2 characters; never returns the caller. */
    @GetMapping("/search")
    public List<PublicUserProfileResponse> search(@AuthenticationPrincipal Jwt jwt,
                                                  @RequestParam("q") String query,
                                                  @RequestParam(required = false, defaultValue = "20") int limit) {
        return profiles.searchByName(userId(jwt), query, limit).stream()
                .map(user -> PublicUserProfileResponse.summary(user, media)).toList();
    }

    @GetMapping("/{userId}")
    public PublicUserProfileResponse getUserProfile(@PathVariable UUID userId) {
        return PublicUserProfileResponse.from(profiles.getPublicProfile(userId), media,
                garage.primary(userId).orElse(null));
    }

    private static UUID userId(Jwt jwt) {
        String subject = jwt.getSubject();
        if (subject == null) throw new IllegalStateException("Access token has no subject");
        return UUID.fromString(subject);
    }
}
