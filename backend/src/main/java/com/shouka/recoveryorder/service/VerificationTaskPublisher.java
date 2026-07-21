package com.shouka.recoveryorder.service;

import com.shouka.recoveryorder.messaging.VerificationTaskMessage;

public interface VerificationTaskPublisher {

    void publish(VerificationTaskMessage message);
}
