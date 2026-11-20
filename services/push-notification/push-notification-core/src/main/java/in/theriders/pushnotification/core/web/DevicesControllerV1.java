package in.theriders.pushnotification.core.web;

import in.theriders.pushnotification.core.model.RegisterDeviceCommand;
import in.theriders.pushnotification.core.service.DeviceService;
import in.theriders.pushnotification.core.web.dto.RegisterDeviceRequest;
import in.theriders.platform.web.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The caller's push devices. The app registers its FCM token after login and removes it on logout. */
@RestController
@RequestMapping("/api/v1/users/me/devices")
public class DevicesControllerV1 {

    private final DeviceService devices;

    public DevicesControllerV1(DeviceService devices) {
        this.devices = devices;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody RegisterDeviceRequest request) {
        devices.register(CurrentUser.id(jwt), new RegisterDeviceCommand(request.token().strip(), request.platform(), request.appVersion()));
    }

    @DeleteMapping("/{token}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregister(@AuthenticationPrincipal Jwt jwt, @PathVariable String token) {
        devices.unregister(CurrentUser.id(jwt), token);
    }
}
