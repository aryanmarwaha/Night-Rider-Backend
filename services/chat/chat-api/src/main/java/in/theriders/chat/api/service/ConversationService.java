package in.theriders.chat.api.service;

import in.theriders.chat.api.model.ConversationSummary;
import in.theriders.chat.api.model.CreateConversationCommand;
import java.util.Optional;
import java.util.UUID;

/** Public conversation API for other modules (e.g. the ride service creating a ride's group chat). */
public interface ConversationService {

    ConversationSummary create(CreateConversationCommand command);

    Optional<ConversationSummary> findById(UUID conversationId);
}
