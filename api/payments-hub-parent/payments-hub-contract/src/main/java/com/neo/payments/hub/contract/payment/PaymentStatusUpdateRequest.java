package com.neo.payments.hub.contract.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PaymentStatusUpdateRequest(

        @NotBlank
        String paymentId,

        @NotNull
        PaymentStatus paymentStatus

) {
}