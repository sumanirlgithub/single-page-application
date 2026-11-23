package com.neo.payments.hub.business.service;


import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateRequest;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateResponse;
import com.neo.payments.hub.contract.payment.PaymentStatusUpdateRequest;
import com.neo.payments.hub.contract.payment.PaymentStatusUpdateResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentStatusUpdateService {

    private final PaymentStatusUpdateTransactionService transactionService;

    public BulkPaymentStatusUpdateResponse updatePaymentStatuses(
            BulkPaymentStatusUpdateRequest request) {

        List<PaymentStatusUpdateResult> results = new ArrayList<>();
        Set<String> paymentIds = new HashSet<>();

        for (PaymentStatusUpdateRequest payment : request.payments()) {

            if (!paymentIds.add(payment.paymentId())) {
                results.add(new PaymentStatusUpdateResult(
                        payment.paymentId(),
                        false,
                        "Duplicate paymentId in request"
                ));
                continue;
            }

            try {
                transactionService.updateStatus(
                        payment.paymentId(),
                        payment.paymentStatus()
                );

                results.add(new PaymentStatusUpdateResult(
                        payment.paymentId(),
                        true,
                        "Payment status updated successfully"
                ));

            } catch (Exception exception) {

                log.error(
                        "Payment status update failed. paymentId={}",
                        payment.paymentId(),
                        exception
                );

                results.add(new PaymentStatusUpdateResult(
                        payment.paymentId(),
                        false,
                        exception.getMessage()
                ));
            }
        }

        long successCount = results.stream()
                .filter(PaymentStatusUpdateResult::success)
                .count();

        return new BulkPaymentStatusUpdateResponse(
                results.size(),
                (int) successCount,
                results.size() - (int) successCount,
                results
        );
    }
}