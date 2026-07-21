package com.shouka.recoveryorder;

import com.shouka.recoveryorder.messaging.VerificationTaskMessage;
import com.shouka.recoveryorder.service.VerificationTaskPublisher;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class InMemoryVerificationTaskPublisher implements VerificationTaskPublisher {

    private final List<VerificationTaskMessage> messages = new CopyOnWriteArrayList<>();

    @Override
    public void publish(VerificationTaskMessage message) {
        messages.add(message);
    }

    public List<VerificationTaskMessage> messages() {
        return List.copyOf(messages);
    }

    public void clear() {
        messages.clear();
    }
}
