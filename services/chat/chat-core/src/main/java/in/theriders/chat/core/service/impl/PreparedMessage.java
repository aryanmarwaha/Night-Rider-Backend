package in.theriders.chat.core.service.impl;

import in.theriders.chat.core.persistence.entity.MessageMetadata;

/** Validated, normalised content and metadata, ready to store. */
record PreparedMessage(String content, MessageMetadata metadata) {
}
