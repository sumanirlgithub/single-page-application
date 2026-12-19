
package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.mapper.payment.PaymentMapper;
import com.neo.payments.hub.business.mapper.payment.PaymentMapperRegistry;
import com.neo.payments.hub.business.validator.PaymentValidator;
import com.neo.payments.hub.business.validator.PaymentValidatorManager;
import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.web.Environment;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentWorkflowService {

    private final PaymentServiceManager paymentServiceManager;
    private final PaymentMapperRegistry paymentMapperRegistry;
    private final PaymentValidatorManager paymentValidatorManager;

    public Payment createPayment(PaymentDTO paymentDTO) {

        Objects.requireNonNull(
                paymentDTO,
                "Payment request is required"
        );

        Objects.requireNonNull(
                paymentDTO.getPaymentMethod(),
                "Payment method is required"
        );

        ApplicableWrapper applicableWrapper =
                new ApplicableWrapper(
                        paymentDTO.getPaymentMethod(),
                        "REVENUE"
                );

        PaymentValidator<PaymentDTO> paymentValidator =
                paymentValidatorManager.getRelevantValidator(
                        applicableWrapper
                );

        paymentValidator.validatePayment(paymentDTO);

        String paymentId = generatePaymentId();
        Instant now = Instant.now();

        PaymentMapper mapper =
                paymentMapperRegistry.getMapper(paymentDTO);

        Payment payment = mapper.toDomain(
                paymentDTO,
                paymentId,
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
