package com.neo.payments.hub.business.payment.status;

import com.neo.payments.hub.contract.payment.PaymentStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class PaymentStatusTransitionPolicy {

    private static final Map<PaymentStatus, Set<PaymentStatus>> ALLOWED_TRANSITIONS =
            createAllowedTransitions();

    public boolean isAllowed(
            PaymentStatus currentStatus,
            PaymentStatus newStatus) {

        return ALLOWED_TRANSITIONS
                .getOrDefault(currentStatus, EnumSet.noneOf(PaymentStatus.class))
                .contains(newStatus);
    }

    private static Map<PaymentStatus, Set<PaymentStatus>> createAllowedTransitions() {

        Map<PaymentStatus, Set<PaymentStatus>> transitions =
                new EnumMap<>(PaymentStatus.class);

//        transitions.put(
//                PaymentStatus.RECEIVED,
//                EnumSet.of(
//                        PaymentStatus.XML_GENERATED,
//                        PaymentStatus.FAILED,
//                        PaymentStatus.REJECTED
//                )
//        );

        transitions.put(
                PaymentStatus.RECEIVED,
                EnumSet.of(
                        PaymentStatus.SUBMITTED,
                        PaymentStatus.PENDING_CONFIRMATION,
                        PaymentStatus.REJECTED,
                        PaymentStatus.FAILED
                )
        );

        transitions.put(
                PaymentStatus.SUBMITTED,
                EnumSet.of(
                        PaymentStatus.COLLECTED,
                        PaymentStatus.PENDING_CONFIRMATION,
                        PaymentStatus.REJECTED,
                        PaymentStatus.FAILED
                )
        );

        transitions.put(
                PaymentStatus.PENDING_CONFIRMATION,
                EnumSet.of(
                        PaymentStatus.SUBMITTED,
                        PaymentStatus.COLLECTED,
                        PaymentStatus.REJECTED,
                        PaymentStatus.FAILED
                )
        );

        return Map.copyOf(transitions);
    }
}