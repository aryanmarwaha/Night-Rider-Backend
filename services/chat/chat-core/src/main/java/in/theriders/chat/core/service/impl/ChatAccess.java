package in.theriders.chat.core.service.impl;

import in.theriders.chat.api.model.ConversationRole;
import in.theriders.chat.core.model.ChatErrors;
import in.theriders.chat.core.persistence.entity.ConversationEntity;
import in.theriders.chat.core.persistence.entity.ConversationMemberEntity;
import in.theriders.chat.core.persistence.repository.ConversationMemberRepository;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Membership and role checks shared by the chat services. Non-members always get 404, never 403. */
@Component
class ChatAccess {

    private final ConversationMemberRepository members;

    ChatAccess(ConversationMemberRepository members) {
        this.members = members;
    }

    /** The caller's active membership (with its conversation), or 404. */
    ConversationMemberEntity requireMember(UUID conversationId, UUID userId) {
        return members.findMember(conversationId, userId)
                .filter(ConversationMemberEntity::isActive)
                .orElseThrow(ChatErrors.ConversationNotFoundException::new);
    }

    /** Active member of a conversation that is not archived. */
    ConversationMemberEntity requireMemberOfActiveConversation(UUID conversationId, UUID userId) {
        ConversationMemberEntity member = requireMember(conversationId, userId);
        requireActive(member.getConversation());
        return member;
    }

    ConversationMemberEntity requireAdmin(UUID conversationId, UUID userId) {
        ConversationMemberEntity member = requireMemberOfActiveConversation(conversationId, userId);
        if (!member.getRole().atLeast(ConversationRole.ADMIN)) throw new ChatErrors.NotConversationAdminException();
        return member;
    }

    ConversationMemberEntity requireOwner(UUID conversationId, UUID userId) {
        ConversationMemberEntity member = requireMemberOfActiveConversation(conversationId, userId);
        if (member.getRole() != ConversationRole.OWNER) throw new ChatErrors.NotConversationOwnerException();
        return member;
    }

    static void requireActive(ConversationEntity conversation) {
        if (!conversation.isActive()) throw new ChatErrors.ConversationArchivedException();
    }
}
