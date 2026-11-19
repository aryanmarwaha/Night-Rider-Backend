package in.theriders.ride.core.service.impl;

import in.theriders.chat.api.model.ConversationRole;
import in.theriders.chat.api.model.ConversationSummary;
import in.theriders.chat.api.model.CreateConversationCommand;
import in.theriders.chat.api.model.SystemEvent;
import in.theriders.chat.api.model.SystemMessageCommand;
import in.theriders.chat.api.service.ConversationMembershipService;
import in.theriders.chat.api.service.ConversationService;
import in.theriders.chat.api.service.SystemMessageService;
import in.theriders.ride.core.model.ConversationLinkCommand;
import in.theriders.ride.core.model.RideErrors;
import in.theriders.ride.core.persistence.entity.ParticipantStatus;
import in.theriders.ride.core.persistence.entity.RideEntity;
import in.theriders.ride.core.persistence.entity.RideParticipantEntity;
import in.theriders.ride.core.persistence.repository.RideParticipantRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Keeps a ride's linked conversation in step with its riders, through the chat service's public API only (same transaction).
 * <p>
 * Rules: a JOINED rider becomes a chat MEMBER ({@code addedToConversation=true} only if the ride actually added them).
 * When a rider leaves/is removed, or the chat is unlinked, they lose the chat only if a ride of that chat added them,
 * they are not JOINED in another ride of the same chat, and they are a plain MEMBER (owners/admins are never removed).
 */
@Component
class RideConversationSync {

    private static final Logger log = LoggerFactory.getLogger(RideConversationSync.class);
    private static final int MAX_CONVERSATION_TITLE = 80;

    private final ConversationService conversations;
    private final ConversationMembershipService memberships;
    private final SystemMessageService systemMessages;
    private final RideParticipantRepository participants;

    RideConversationSync(ConversationService conversations,
                         ConversationMembershipService memberships,
                         SystemMessageService systemMessages,
                         RideParticipantRepository participants) {
        this.conversations = conversations;
        this.memberships = memberships;
        this.systemMessages = systemMessages;
        this.participants = participants;
    }

    /** Creates or attaches the conversation, back-fills JOINED riders and posts RIDE_LINKED. */
    void link(RideEntity ride, UUID actorId, ConversationLinkCommand command) {
        if (command.mode() == null) throw new RideErrors.InvalidConversationLinkException("mode is required.");
        UUID conversationId = switch (command.mode()) {
            case CREATE -> {
                if (command.conversationId() != null) {
                    throw new RideErrors.InvalidConversationLinkException("Don't send conversationId with mode CREATE.");
                }
                String title = ride.getTitle().length() > MAX_CONVERSATION_TITLE
                        ? ride.getTitle().substring(0, MAX_CONVERSATION_TITLE).strip()
                        : ride.getTitle();
                yield conversations.create(new CreateConversationCommand(actorId, title, null)).id();
            }
            case ATTACH -> requireAttachable(command.conversationId(), actorId);
        };
        if (conversationId.equals(ride.getConversationId())) return;
        if (ride.getConversationId() != null) unlink(ride);

        ride.setConversationId(conversationId);
        List<RideParticipantEntity> joined = participants.findByRideAndStatus(ride.getId(), ParticipantStatus.JOINED);
        Set<UUID> added = memberships.addMembers(conversationId, joined.stream().map(RideParticipantEntity::getUserId).toList());
        joined.stream().filter(p -> added.contains(p.getUserId())).forEach(p -> p.setAddedToConversation(true));

        systemMessages.post(new SystemMessageCommand(conversationId, SystemEvent.RIDE_LINKED, actorId, ride.getId()));
        log.info("rides.conversation_linked rideId={} conversationId={} mode={}", ride.getId(), conversationId, command.mode());
    }

    /** Clears the link and takes back chat memberships this ride gave (see class rules). */
    void unlink(RideEntity ride) {
        UUID conversationId = ride.getConversationId();
        if (conversationId == null) return;
        ride.setConversationId(null);
        for (RideParticipantEntity participant : participants.findAddedToConversation(ride.getId())) {
            participant.setAddedToConversation(false);
            List<RideParticipantEntity> others = participants.findInOtherRidesOfConversation(
                    participant.getUserId(), conversationId, ride.getId());
            Optional<RideParticipantEntity> stillRiding = others.stream().filter(RideParticipantEntity::isJoined).findFirst();
            if (stillRiding.isPresent()) {
                // Hand the "we added them" responsibility to the ride that keeps them in the chat.
                stillRiding.get().setAddedToConversation(true);
            } else {
                memberships.removeMember(conversationId, participant.getUserId());
            }
        }
        log.info("rides.conversation_unlinked rideId={} conversationId={}", ride.getId(), conversationId);
    }

    void onJoined(RideEntity ride, RideParticipantEntity participant) {
        if (ride.getConversationId() == null) return;
        Set<UUID> added = memberships.addMembers(ride.getConversationId(), List.of(participant.getUserId()));
        if (added.contains(participant.getUserId())) participant.setAddedToConversation(true);
    }

    /** Call after the participant's status changed away from JOINED. */
    void onDeparted(RideEntity ride, RideParticipantEntity participant) {
        UUID conversationId = ride.getConversationId();
        if (conversationId == null) return;
        List<RideParticipantEntity> others = participants.findInOtherRidesOfConversation(
                participant.getUserId(), conversationId, ride.getId());
        if (others.stream().anyMatch(RideParticipantEntity::isJoined)) return;
        boolean addedByARide = participant.isAddedToConversation()
                || others.stream().anyMatch(RideParticipantEntity::isAddedToConversation);
        if (!addedByARide) return;
        memberships.removeMember(conversationId, participant.getUserId());
        participant.setAddedToConversation(false);
        others.forEach(other -> other.setAddedToConversation(false));
    }

    private UUID requireAttachable(UUID conversationId, UUID actorId) {
        if (conversationId == null) {
            throw new RideErrors.InvalidConversationLinkException("conversationId is required with mode ATTACH.");
        }
        ConversationRole role = memberships.activeRole(conversationId, actorId)
                .orElseThrow(RideErrors.ConversationNotFoundException::new);
        if (!role.atLeast(ConversationRole.ADMIN)) throw new RideErrors.NotConversationAdminException();
        ConversationSummary summary = conversations.findById(conversationId)
                .orElseThrow(RideErrors.ConversationNotFoundException::new);
        if (!summary.active()) throw new RideErrors.ConversationArchivedException();
        return conversationId;
    }
}
