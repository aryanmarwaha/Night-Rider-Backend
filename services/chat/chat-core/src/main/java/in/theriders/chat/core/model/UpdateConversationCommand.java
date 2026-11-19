package in.theriders.chat.core.model;

/**
 * Partial update; null fields are left unchanged. An empty {@code description} clears it.
 * {@code displayPictureKey} must be a confirmed upload from the display-picture upload URL.
 */
public record UpdateConversationCommand(String title, String description, String displayPictureKey) {
}
