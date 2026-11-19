package in.theriders.chat.core.web;

import in.theriders.chat.core.model.MessageImageInput;
import in.theriders.chat.core.model.MessageView;
import in.theriders.chat.core.model.SendMessageCommand;
import in.theriders.chat.core.model.SendMessageResult;
import in.theriders.chat.core.service.MessageService;
import in.theriders.chat.core.web.dto.EditMessageRequest;
import in.theriders.chat.core.web.dto.MessageMetadataRequest;
import in.theriders.chat.core.web.dto.SendMessageRequest;
import in.theriders.chat.core.web.dto.UploadUrlRequest;
import in.theriders.media.api.model.UploadTicket;
import in.theriders.platform.common.CursorPage;
import in.theriders.platform.web.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}/messages")
public class MessagesControllerV1 {

    private final MessageService messages;

    public MessagesControllerV1(MessageService messages) {
        this.messages = messages;
    }

    @GetMapping
    public CursorPage<MessageView> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                        @RequestParam(required = false) UUID before,
                                        @RequestParam(required = false) UUID after,
                                        @RequestParam(required = false) Integer limit) {
        return messages.list(CurrentUser.id(jwt), conversationId, before, after, limit);
    }

    /** 201 for a new message, 200 when the same {@code clientMessageId} was already sent (safe retry). */
    @PostMapping
    public ResponseEntity<MessageView> send(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                            @Valid @RequestBody SendMessageRequest request) {
        MessageMetadataRequest metadata = request.metadata();
        List<MessageImageInput> images = metadata == null || metadata.images() == null ? null
                : metadata.images().stream()
                        .map(image -> new MessageImageInput(image.mediaKey(), image.width(), image.height()))
                        .toList();
        SendMessageResult result = messages.send(CurrentUser.id(jwt), conversationId, new SendMessageCommand(
                request.clientMessageId(),
                request.messageType(),
                request.content(),
                images,
                metadata == null ? null : metadata.rideRefId(),
                request.replyToMessageId()));
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.message());
    }

    @PostMapping("/upload-url")
    public UploadTicket imageUploadUrl(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                                       @Valid @RequestBody UploadUrlRequest request) {
        return messages.createImageUpload(CurrentUser.id(jwt), conversationId, request.contentType(), request.sizeBytes());
    }

    @PatchMapping("/{messageId}")
    public MessageView edit(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId,
                            @PathVariable UUID messageId, @Valid @RequestBody EditMessageRequest request) {
        return messages.edit(CurrentUser.id(jwt), conversationId, messageId, request.content());
    }

    @DeleteMapping("/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID conversationId, @PathVariable UUID messageId) {
        messages.delete(CurrentUser.id(jwt), conversationId, messageId);
    }
}
