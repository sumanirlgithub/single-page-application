
package com.neo.payments.hub.contract.payment;

public enum PaymentStatus {

    RECEIVED,
    VALIDATED,
    XML_GENERATED,
    SUBMITTED,
    ACCEPTED,
    REJECTED,
    COMPLETED,
    RETURNED;

    public boolean canTransitionTo(PaymentStatus newStatus) {

        return switch (this) {

            case RECEIVED ->
                    newStatus == VALIDATED
                            || newStatus == REJECTED;

            case VALIDATED ->
                    newStatus == XML_GENERATED
                            || newStatus == REJECTED;

            case XML_GENERATED ->
                    newStatus == SUBMITTED
                            || newStatus == REJECTED;

            case SUBMITTED ->
                    newStatus == ACCEPTED
                            || newStatus == REJECTED;

            case ACCEPTED ->
                    newStatus == COMPLETED
                            || newStatus == RETURNED;

            case COMPLETED ->
                    newStatus == RETURNED;

            case REJECTED, RETURNED ->
                    false;
        };
    }
}
