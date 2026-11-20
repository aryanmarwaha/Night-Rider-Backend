package in.theriders.chat.core.web;

import in.theriders.chat.core.model.ConversationView;
import in.theriders.chat.core.model.MemberView;
import in.theriders.chat.core.model.NewConversationCommand;
import in.theriders.chat.core.model.UpdateConversationCommand;
import in.theriders.chat.core.service.ConversationManagementService;
import in.theriders.chat.core.service.MemberManagementService;
import in.theriders.chat.core.web.dto.AddMembersRequest;
import in.theriders.chat.core.web.dto.ChangeRoleRequest;
import in.theriders.chat.core.web.dto.CreateConversationRequest;
import in.theriders.chat.core.web.dto.InboxRoleFilter;
import in.theriders.chat.core.web.dto.MarkReadRequest;
import in.theriders.chat.core.web.dto.MyMembershipSettings;
import in.theriders.chat.core.web.dto.UpdateConversationRequest;
import in.theriders.chat.core.web.dto.UploadUrlRequest;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.web.CurrentUser;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Conversations, members, pins and read markers. All endpoints need an access token; non-members get 404. */
@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationsControllerV1 {

    private final ConversationManagementService conversations;
    private final MemberManagementService members;

    public ConversationsControllerV1(ConversationManagementService conversations, MemberManagementService members) {
        this.conversations = conversations;
        this.members = members;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationView create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateConversationRequest request) {
        return conversations.create(CurrentUser.id(jwt),
                new NewConversationCommand(request.title(), request.description(), request.memberIds()));
    }

    /** {@code role=ADMIN} lists only group chats where the caller is OWNER or ADMIN (chats a ride can attach to). */
    @GetMapping
    public CursorPage<ConversationView> inbox(@AuthenticationPrincipal Jwt jwt,
                                              @RequestParam(required = false) InboxRoleFilter role,
                                              @RequestParam(required = false) String cursor,
                                              @RequestParam(required = false) Integer limit) {
        return conversations.inbox(CurrentUser.id(jwt), role == InboxRoleFilter.ADMIN, cursor, limit);
    }

    @GetMapping("/{conversationId}")
    public ConversationView get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId) {
        return conversations.get(CurrentUser.id(jwt), conversationId);
    }

    @PatchMapping("/{conversationId}")
    public ConversationView update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                   @Valid @RequestBody UpdateConversationRequest request) {
        return conversations.update(CurrentUser.id(jwt), conversationId,
                new UpdateConversationCommand(request.title(), request.description(), request.displayPictureKey()));
    }

    @DeleteMapping("/{conversationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId) {
        conversations.archive(CurrentUser.id(jwt), conversationId);
    }

    @PostMapping("/{conversationId}/display-picture/upload-url")
    public UploadTicket displayPictureUploadUrl(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                                @Valid @RequestBody UploadUrlRequest request) {
        return conversations.createDisplayPictureUpload(CurrentUser.id(jwt), conversationId,
                request.contentType(), request.sizeBytes());
    }

    @DeleteMapping("/{conversationId}/display-picture")
    public ConversationView removeDisplayPicture(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId) {
        return conversations.removeDisplayPicture(CurrentUser.id(jwt), conversationId);
    }

    @PutMapping("/{conversationId}/pins/{messageId}")
    public ConversationView pin(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                @PathVariable UUID messageId) {
        return conversations.pin(CurrentUser.id(jwt), conversationId, messageId);
    }

    @DeleteMapping("/{conversationId}/pins/{messageId}")
    public ConversationView unpin(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                  @PathVariable UUID messageId) {
        return conversations.unpin(CurrentUser.id(jwt), conversationId, messageId);
    }

    @GetMapping("/{conversationId}/members")
    public CursorPage<MemberView> members(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                          @RequestParam(required = false) String cursor,
                                          @RequestParam(required = false) Integer limit) {
        return members.list(CurrentUser.id(jwt), conversationId, cursor, limit);
    }

    @PostMapping("/{conversationId}/members")
    public List<MemberView> addMembers(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                       @Valid @RequestBody AddMembersRequest request) {
        return members.add(CurrentUser.id(jwt), conversationId, request.userIds());
    }

    @PatchMapping("/{conversationId}/members/{userId}")
    public MemberView changeRole(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                 @PathVariable UUID userId, @Valid @RequestBody ChangeRoleRequest request) {
        return members.changeRole(CurrentUser.id(jwt), conversationId, userId, request.role());
    }

    @DeleteMapping("/{conversationId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                             @PathVariable UUID userId) {
        members.remove(CurrentUser.id(jwt), conversationId, userId);
    }

    @PostMapping("/{conversationId}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId) {
        members.leave(CurrentUser.id(jwt), conversationId);
    }

    /** The caller's own settings for this chat. Today: {@code mutedUntil} (null unmutes). */
    @PatchMapping("/{conversationId}/me")
    public MyMembershipSettings updateMySettings(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                                 @RequestBody MyMembershipSettings request) {
        return new MyMembershipSettings(members.mute(CurrentUser.id(jwt), conversationId, request.mutedUntil()));
    }

    @PostMapping("/{conversationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                         @Valid @RequestBody MarkReadRequest request) {
        members.markRead(CurrentUser.id(jwt), conversationId, request.lastReadMessageId());
    }
}
