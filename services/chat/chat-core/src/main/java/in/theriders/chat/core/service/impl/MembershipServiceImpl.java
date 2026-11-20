package in.theriders.chat.core.service.impl;

import in.theriders.chat.api.model.ConversationRole;
import in.theriders.chat.api.service.ConversationMembershipService;
import in.theriders.chat.core.config.ChatProperties;
import in.theriders.chat.core.model.ChatErrors;
import in.theriders.chat.core.model.ConversationChangedEvent;
import in.theriders.chat.core.model.MemberView;
import in.theriders.chat.core.model.MembersChangedEvent;
import in.theriders.chat.core.model.ReadMarkerMovedEvent;
import in.theriders.chat.core.persistence.entity.ConversationEntity;
import in.theriders.chat.core.persistence.entity.ConversationMemberEntity;
import in.theriders.chat.core.persistence.entity.ConversationStatus;
import in.theriders.chat.core.persistence.entity.MemberStatus;
import in.theriders.chat.core.persistence.repository.ConversationMemberRepository;
import in.theriders.chat.core.persistence.repository.ConversationRepository;
import in.theriders.chat.core.persistence.repository.MessageRepository;
import in.theriders.chat.core.service.MemberManagementService;
import in.theriders.platform.common.Cursor;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.common.PageLimits;
import in.theriders.platform.common.TimeOrderedIds;
import in.theriders.user.api.model.UserPublicProfile;
import in.theriders.user.api.service.UserLookupService;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MembershipServiceImpl implements ConversationMembershipService, MemberManagementService {

    private static final Logger log = LoggerFactory.getLogger(MembershipServiceImpl.class);

    private final ConversationRepository conversations;
    private final ConversationMemberRepository members;
    private final MessageRepository messages;
    private final ChatAccess access;
    private final UserLookupService users;
    private final ChatProperties properties;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public MembershipServiceImpl(ConversationRepository conversations,
                                 ConversationMemberRepository members,
                                 MessageRepository messages,
                                 ChatAccess access,
                                 UserLookupService users,
                                 ChatProperties properties,
                                 Clock clock,
                                 ApplicationEventPublisher events) {
        this.conversations = conversations;
        this.members = members;
        this.messages = messages;
        this.access = access;
        this.users = users;
        this.properties = properties;
        this.clock = clock;
        this.events = events;
    }

    // ---------------------------------------------------------------- public module API

    @Override
    @Transactional
    public Set<UUID> addMembers(UUID conversationId, Collection<UUID> userIds) {
        ConversationEntity conversation = conversations.findById(conversationId)
                .orElseThrow(ChatErrors.ConversationNotFoundException::new);
        if (!conversation.isActive() || userIds.isEmpty()) return Set.of();
        Set<UUID> added = activate(conversation, new LinkedHashSet<>(userIds), false);
        if (!added.isEmpty()) {
            log.info("chat.members_added conversationId={} count={}", conversationId, added.size());
            events.publishEvent(new MembersChangedEvent(conversationId, added, Set.of(), Set.of()));
        }
        return added;
    }

    @Override
    @Transactional
    public boolean removeMember(UUID conversationId, UUID userId) {
        Optional<ConversationMemberEntity> member = members.findMember(conversationId, userId)
                .filter(ConversationMemberEntity::isActive)
                .filter(found -> found.getRole() == ConversationRole.MEMBER);
        member.ifPresent(found -> {
            found.deactivate(MemberStatus.REMOVED, clock.instant());
            events.publishEvent(new MembersChangedEvent(conversationId, Set.of(), Set.of(userId), Set.of()));
        });
        return member.isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ConversationRole> activeRole(UUID conversationId, UUID userId) {
        return members.findMember(conversationId, userId)
                .filter(ConversationMemberEntity::isActive)
                .map(ConversationMemberEntity::getRole);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> activeMemberIds(UUID conversationId) {
        return Set.copyOf(members.findActiveUserIds(conversationId));
    }

    // ---------------------------------------------------------------- API

    @Override
    @Transactional(readOnly = true)
    public CursorPage<MemberView> list(UUID userId, UUID conversationId, String cursor, Integer limit) {
        access.requireMember(conversationId, userId);
        int size = PageLimits.clamp(limit, properties.defaultPageSize(), properties.maxPageSize());
        Cursor after = Cursor.decode(cursor);
        List<ConversationMemberEntity> rows = after == null
                ? members.findActivePage(conversationId, size + 1)
                : members.findActivePageAfter(conversationId, after.sortKey(), after.id(), size + 1);
        CursorPage<ConversationMemberEntity> page = CursorPage.of(rows, size,
                row -> new Cursor(row.getJoinedAt(), row.getId()).encode());
        Map<UUID, UserPublicProfile> profiles = users.findPublicProfiles(
                page.items().stream().map(ConversationMemberEntity::getUserId).toList());
        // Deactivated users are left out of the page (the cursor still advances past them).
        return new CursorPage<>(page.items().stream()
                .filter(row -> profiles.containsKey(row.getUserId()))
                .map(row -> toView(row, profiles.get(row.getUserId())))
                .toList(), page.nextCursor());
    }

    @Override
    @Transactional
    public List<MemberView> add(UUID userId, UUID conversationId, Set<UUID> newMemberIds) {
        ConversationMemberEntity me = access.requireAdmin(conversationId, userId);
        Set<UUID> candidates = new LinkedHashSet<>(newMemberIds);
        candidates.remove(userId);
        if (candidates.isEmpty()) return List.of();
        Map<UUID, UserPublicProfile> profiles = users.findPublicProfiles(candidates);
        if (!profiles.keySet().containsAll(candidates)) throw new ChatErrors.InvalidMembersException();

        Set<UUID> added = activate(me.getConversation(), candidates, true);
        if (!added.isEmpty()) events.publishEvent(new MembersChangedEvent(conversationId, added, Set.of(), Set.of()));
        return members.findMembers(conversationId, added).stream()
                .map(row -> toView(row, profiles.get(row.getUserId())))
                .toList();
    }

    @Override
    @Transactional
    public MemberView changeRole(UUID userId, UUID conversationId, UUID memberId, ConversationRole role) {
        ConversationMemberEntity me = access.requireOwner(conversationId, userId);
        if (memberId.equals(userId)) {
            throw new ChatErrors.InvalidMemberOperationException("You can't change your own role. Transfer ownership instead.");
        }
        ConversationMemberEntity target = requireActiveMember(conversationId, memberId);
        if (role == ConversationRole.OWNER) {
            me.setRole(ConversationRole.ADMIN);
            log.info("chat.ownership_transferred conversationId={}", conversationId);
        }
        target.setRole(role);
        Set<UUID> changed = role == ConversationRole.OWNER ? Set.of(memberId, userId) : Set.of(memberId);
        events.publishEvent(new MembersChangedEvent(conversationId, Set.of(), Set.of(), changed));
        return toView(target, users.findPublicProfiles(List.of(memberId)).get(memberId));
    }

    @Override
    @Transactional
    public void remove(UUID userId, UUID conversationId, UUID memberId) {
        ConversationMemberEntity me = access.requireAdmin(conversationId, userId);
        if (memberId.equals(userId)) {
            throw new ChatErrors.InvalidMemberOperationException("Use leave to remove yourself.");
        }
        ConversationMemberEntity target = requireActiveMember(conversationId, memberId);
        boolean allowed = me.getRole() == ConversationRole.OWNER
                ? target.getRole() != ConversationRole.OWNER
                : target.getRole() == ConversationRole.MEMBER;
        if (!allowed) throw new ChatErrors.NotConversationOwnerException();
        target.deactivate(MemberStatus.REMOVED, clock.instant());
        events.publishEvent(new MembersChangedEvent(conversationId, Set.of(), Set.of(memberId), Set.of()));
    }

    @Override
    @Transactional
    public void leave(UUID userId, UUID conversationId) {
        ConversationMemberEntity me = access.requireMember(conversationId, userId);
        boolean wasOwner = me.getRole() == ConversationRole.OWNER;
        me.deactivate(MemberStatus.LEFT, clock.instant());
        members.flush();

        if (!wasOwner) {
            events.publishEvent(new MembersChangedEvent(conversationId, Set.of(), Set.of(userId), Set.of()));
            return;
        }
        Optional<ConversationMemberEntity> successor = oldest(conversationId, ConversationRole.ADMIN)
                .or(() -> oldest(conversationId, ConversationRole.MEMBER));
        if (successor.isPresent()) {
            successor.get().setRole(ConversationRole.OWNER);
            events.publishEvent(new MembersChangedEvent(conversationId, Set.of(), Set.of(userId), Set.of(successor.get().getUserId())));
            log.info("chat.ownership_passed conversationId={}", conversationId);
        } else {
            me.getConversation().setStatus(ConversationStatus.ARCHIVED);
            events.publishEvent(new MembersChangedEvent(conversationId, Set.of(), Set.of(userId), Set.of()));
            events.publishEvent(new ConversationChangedEvent(conversationId));
            log.info("chat.conversation_archived_empty conversationId={}", conversationId);
        }
    }

    @Override
    @Transactional
    public Instant mute(UUID userId, UUID conversationId, Instant mutedUntil) {
        ConversationMemberEntity me = access.requireMember(conversationId, userId);
        Instant value = mutedUntil == null || !mutedUntil.isAfter(clock.instant()) ? null : mutedUntil;
        me.setMutedUntil(value);
        return value;
    }

    @Override
    @Transactional
    public void markRead(UUID userId, UUID conversationId, UUID lastReadMessageId) {
        ConversationMemberEntity me = access.requireMember(conversationId, userId);
        messages.findInConversation(conversationId, lastReadMessageId)
                .orElseThrow(ChatErrors.MessageNotFoundException::new);
        if (me.getLastReadMessageId() == null || lastReadMessageId.compareTo(me.getLastReadMessageId()) > 0) {
            me.setLastReadMessageId(lastReadMessageId);
            me.setLastReadAt(clock.instant());
            events.publishEvent(new ReadMarkerMovedEvent(conversationId, userId, lastReadMessageId));
        }
    }

    // ---------------------------------------------------------------- helpers

    /**
     * Activates the users (new rows or re-activated LEFT/REMOVED rows). {@code strictLimit} throws when the member limit
     * would be exceeded; otherwise users beyond the limit are skipped.
     */
    private Set<UUID> activate(ConversationEntity conversation, Set<UUID> userIds, boolean strictLimit) {
        Instant now = clock.instant();
        Map<UUID, ConversationMemberEntity> existing = members.findMembers(conversation.getId(), userIds).stream()
                .collect(Collectors.toMap(ConversationMemberEntity::getUserId, Function.identity()));
        List<UUID> toActivate = userIds.stream()
                .filter(id -> existing.get(id) == null || !existing.get(id).isActive())
                .toList();
        long freeSlots = properties.maxMembers() - members.countByStatus(conversation.getId(), MemberStatus.ACTIVE);
        if (toActivate.size() > freeSlots) {
            if (strictLimit) throw new ChatErrors.MemberLimitReachedException();
            log.warn("chat.member_limit_reached conversationId={} skipped={}", conversation.getId(), toActivate.size() - freeSlots);
            toActivate = toActivate.subList(0, (int) Math.max(0, freeSlots));
        }
        Set<UUID> added = new LinkedHashSet<>();
        for (UUID id : toActivate) {
            ConversationMemberEntity row = existing.get(id);
            if (row == null) {
                members.save(new ConversationMemberEntity(TimeOrderedIds.newId(), conversation, id, ConversationRole.MEMBER, now));
            } else {
                row.reactivate(now);
            }
            added.add(id);
        }
        return added;
    }

    private ConversationMemberEntity requireActiveMember(UUID conversationId, UUID memberId) {
        return members.findMember(conversationId, memberId)
                .filter(ConversationMemberEntity::isActive)
                .orElseThrow(ChatErrors.MemberNotFoundException::new);
    }

    private Optional<ConversationMemberEntity> oldest(UUID conversationId, ConversationRole role) {
        return members.findOldestWithRole(conversationId, MemberStatus.ACTIVE, role, PageRequest.of(0, 1))
                .stream()
                .findFirst();
    }

    private static MemberView toView(ConversationMemberEntity row, UserPublicProfile profile) {
        return new MemberView(row.getUserId(), profile == null ? null : profile.displayName(), row.getRole(), row.getJoinedAt(),
                row.getLastReadMessageId());
    }
}
