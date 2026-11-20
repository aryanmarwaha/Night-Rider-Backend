package in.theriders.user.api.event;

import java.util.UUID;

/**
 * Published by the user service when an account is deleted (soft-deactivated). Other services listen after commit
 * ({@code @TransactionalEventListener}) and clean up what they own: organized rides, push devices, chat memberships.
 * Today this is an in-process Spring event; with microservices it becomes a message on a topic.
 */
public record UserDeactivatedEvent(UUID userId) {
}
