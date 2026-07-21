package com.shouka.recoveryorder.service;

import com.shouka.common.util.Hashes;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CardSubmissionRequest;
import com.shouka.recoveryorder.dto.RecoveryOrderDtos.CreateOrderRequest;
import com.shouka.recoveryorder.security.CardDataProtector;
import java.math.RoundingMode;
import org.springframework.stereotype.Component;

@Component
public class OrderRequestHasher {

    private final CardDataProtector cardDataProtector;

    public OrderRequestHasher(CardDataProtector cardDataProtector) {
        this.cardDataProtector = cardDataProtector;
    }

    public String hash(CreateOrderRequest request) {
        StringBuilder canonical = new StringBuilder();
        append(canonical, request.quoteId().toString());
        append(canonical, request.cardProductId().toString());
        append(canonical, request.paymentAccountId().toString());
        append(canonical, request.sourceType());
        append(canonical, request.sourceDescription() == null ? "" : request.sourceDescription().trim());
        for (CardSubmissionRequest card : request.cards()) {
            String cardNo = cardDataProtector.normalizeCardNo(card.cardNo());
            String password = cardDataProtector.normalizeCardPassword(card.cardPassword());
            append(canonical, cardDataProtector.hashCardNo(cardNo));
            append(canonical, Hashes.sha256(password));
            append(canonical, card.faceValue().setScale(2, RoundingMode.UNNECESSARY).toPlainString());
        }
        return Hashes.sha256(canonical.toString());
    }

    private void append(StringBuilder target, String value) {
        target.append(value.length()).append(':').append(value).append('|');
    }
}
