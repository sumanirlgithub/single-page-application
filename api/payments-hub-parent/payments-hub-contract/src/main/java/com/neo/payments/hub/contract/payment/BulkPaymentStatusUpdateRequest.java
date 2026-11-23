package com.neo.payments.hub.contract.payment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BulkPaymentStatusUpdateRequest(

        @NotEmpty
        List<@Valid PaymentStatusUpdateRequest> payments

) {
}