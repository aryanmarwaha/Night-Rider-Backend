package in.theriders.chat.core.service.impl;

import in.theriders.chat.api.spi.RideReference;
import in.theriders.chat.api.spi.RideReferenceResolver;
import in.theriders.chat.core.model.MessageImageView;
import in.theriders.chat.core.model.MessageMetadataView;
import in.theriders.chat.core.model.MessageUserView;
import in.theriders.chat.core.model.MessageView;
import in.theriders.chat.core.persistence.entity.MessageEntity;
import in.theriders.chat.core.persistence.entity.MessageMetadata;
import in.theriders.media.api.service.MediaStorageService;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.service.UserLookupService;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Turns message rows into client views: decodes metadata, presigns image URLs and resolves every referenced ride
 * with ONE batch call to the {@link RideReferenceResolver}, and names senders / SYSTEM actors with ONE user lookup.
 * A failing resolver degrades to {@code ride: null} instead of failing the chat.
 */
@Component
class MessageViewAssembler {

    private static final Logger log = LoggerFactory.getLogger(MessageViewAssembler.class);

    private final MessageMetadataCodec codec;
    private final MediaStorageService media;
    private final ObjectProvider<RideReferenceResolver> rideResolver;
    private final UserLookupService users;

    MessageViewAssembler(MessageMetadataCodec codec,
                         MediaStorageService media,
                         ObjectProvider<RideReferenceResolver> rideResolver,
                         UserLookupService users) {
        this.codec = codec;
        this.media = media;
        this.rideResolver = rideResolver;
        this.users = users;
    }

    MessageView toView(MessageEntity message, UUID viewerId) {
        return toViews(List.of(message), viewerId).getFirst();
    }

    List<MessageView> toViews(Collection<MessageEntity> messages, UUID viewerId) {
        Map<UUID, MessageMetadata> metadataById = new HashMap<>();
        Set<UUID> rideIds = new HashSet<>();
        Set<UUID> userIds = new HashSet<>();
        for (MessageEntity message : messages) {
            if (message.getSenderId() != null) userIds.add(message.getSenderId());
            if (message.isDeleted()) continue;
            MessageMetadata metadata = codec.decode(message.getMetadataJson());
            if (metadata == null) continue;
            metadataById.put(message.getId(), metadata);
            if (metadata.rideRefId() != null) rideIds.add(metadata.rideRefId());
            if (metadata.actorId() != null) userIds.add(metadata.actorId());
        }
        Map<UUID, RideReference> rides = resolveRides(rideIds, viewerId);
        Map<UUID, UserPublicProfile> profiles = users.findPublicProfiles(userIds);

        return messages.stream()
                .map(message -> toView(message, metadataById.get(message.getId()), rides, profiles))
                .toList();
    }

    private MessageView toView(MessageEntity message, MessageMetadata metadata, Map<UUID, RideReference> rides,
                               Map<UUID, UserPublicProfile> profiles) {
        boolean deleted = message.isDeleted();
        MessageMetadataView metadataView = deleted || metadata == null ? null : new MessageMetadataView(
                metadata.images() == null ? null : metadata.images().stream()
                        .map(image -> new MessageImageView(image.mediaKey(), media.readUrl(image.mediaKey()),
                                image.width(), image.height(), image.contentType()))
                        .toList(),
                metadata.rideRefId(),
                metadata.event(),
                metadata.actorId());
        RideReference ride = metadataView != null && metadataView.rideRefId() != null ? rides.get(metadataView.rideRefId()) : null;
        return new MessageView(
                message.getId(),
                message.conversationId(),
                message.getSenderId(),
                userView(message.getSenderId(), profiles),
                message.getMessageType(),
                deleted ? null : message.getContent(),
                metadataView,
                ride,
                message.getReplyToMessageId(),
                message.getClientMessageId(),
                message.getCreatedAt(),
                message.getEditedAt(),
                deleted,
                metadata == null || deleted ? null : userView(metadata.actorId(), profiles));
    }

    private static MessageUserView userView(UUID userId, Map<UUID, UserPublicProfile> profiles) {
        if (userId == null) return null;
        UserPublicProfile profile = profiles.get(userId);
        return new MessageUserView(userId, profile == null ? null : profile.displayName());
    }

    private Map<UUID, RideReference> resolveRides(Set<UUID> rideIds, UUID viewerId) {
        if (rideIds.isEmpty()) return Map.of();
        RideReferenceResolver resolver = rideResolver.getIfAvailable();
        if (resolver == null) return Map.of();
        try {
            return resolver.resolveAll(rideIds, viewerId);
        } catch (RuntimeException ex) {
            log.warn("chat.ride_resolution_failed count={} reason={}", rideIds.size(), ex.getClass().getSimpleName());
            return Map.of();
        }
    }
}
