package in.theriders.chat.api.service;

import in.theriders.chat.api.model.SystemMessageCommand;

/** Posts SYSTEM messages (no sender). Clients can't create these. Runs in the caller's transaction. */
public interface SystemMessageService {

    void post(SystemMessageCommand command);
}
