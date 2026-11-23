package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.mapper.payment.PaymentMapper;
import com.neo.payments.hub.business.mapper.payment.PaymentMapperRegistry;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.contract.payment.PaymentRequest;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.web.Environment;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentWorkflowService {

    private final PaymentServiceManager paymentServiceManager;
    private final PaymentMapperRegistry paymentMapperRegistry;

    @Transactional(rollbackFor = Exception.class)
    public Payment createPayment(
            PaymentRequest request,
            PaymentMethod paymentMethod,
            String submissionId) {

        Objects.requireNonNull(request, "Payment request is required");
        Objects.requireNonNull(paymentMethod, "Payment method is required");
        Objects.requireNonNull(submissionId, "Submission ID is required");

        if (request.paymentMethod() != paymentMethod) {
            throw new IllegalArgumentException(
                    "Payment method does not match the payment request"
            );
        }

        String paymentId = generatePaymentId();
        Instant now = Instant.now();

        PaymentMapper mapper =
                paymentMapperRegistry.getMapper(request);

        Payment payment = mapper.toDomain(
                request,
                paymentId,
                submissionId,
                now
        );

        if (payment.getCreatedAt() == null
                || payment.getUpdatedAt() == null) {

            throw new IllegalStateException(
                    "Payment mapper must populate createdAt and updatedAt"
            );
        }

        PaymentServiceDispatcher paymentService =
                paymentServiceManager.getRelevantService(
                        payment.getPaymentMethod()
                );

        return paymentService.dispatch(
                payment,
                Environment.THIRD_PARTY
        );

    }

    private String generatePaymentId() {
        return "PAY" + UUID.randomUUID()
                .toString()
                .replace("-", "");
    }
}