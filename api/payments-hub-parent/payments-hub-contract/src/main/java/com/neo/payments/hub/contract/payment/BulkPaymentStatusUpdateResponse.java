package com.neo.payments.hub.contract.payment;

import java.util.List;

public record BulkPaymentStatusUpdateResponse(
        int totalCount,
        int successCount,
        int failureCount,
        List<PaymentStatusUpdateResult> results
) {
}