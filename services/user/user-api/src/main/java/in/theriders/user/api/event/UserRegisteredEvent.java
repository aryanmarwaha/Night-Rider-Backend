package in.theriders.user.api.event;

import java.util.UUID;

/**
 * Published by the user service inside the registration transaction. Listeners react after commit (e.g. the
 * pull-notification service sends the welcome notification). With microservices this becomes a broker message.
 */
public record UserRegisteredEvent(UUID userId) {
}
