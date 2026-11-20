package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.persistence.entity.MemberStatus;
import in.theriders.chat.core.persistence.repository.ConversationMemberRepository;
import in.theriders.chat.core.service.MemberManagementService;
import in.theriders.user.api.event.UserDeactivatedEvent;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** A deleted account leaves all its chats, with the usual owner hand-over (one transaction per chat). */
@Component
class ChatAccountCleanup {

    private static final Logger log = LoggerFactory.getLogger(ChatAccountCleanup.class);

    private final ConversationMemberRepository members;
    private final MemberManagementService membership;

    ChatAccountCleanup(ConversationMemberRepository members, MemberManagementService membership) {
        this.members = members;
        this.membership = membership;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onUserDeactivated(UserDeactivatedEvent event) {
        List<UUID> conversations = members.findConversationIdsOfUser(event.userId(), MemberStatus.ACTIVE);
        for (UUID conversationId : conversations) {
            try {
                membership.leave(event.userId(), conversationId);
            } catch (RuntimeException ex) {
                log.warn("chat.cleanup_leave_failed conversationId={} reason={}", conversationId, ex.getClass().getSimpleName());
            }
        }
        log.info("chat.account_cleanup userId={} left={}", event.userId(), conversations.size());
    }
}
