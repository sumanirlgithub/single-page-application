package com.neo.payments.hub.business.strategy.existingpayment;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import com.neo.payments.hub.persistence.payment.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Slf4j
@RequiredArgsConstructor
public class DirectDebitExistingPaymentResolver
        implements ExistingPaymentResolver<PaymentRecord> {

    private final PaymentRepository paymentRepository;

    @Override
    public Optional<PaymentRecord> findExisting(Payment payment) {

        log.info(
                "Checking for existing flexible direct debit payment. originatingSystemReference: {}",
                payment.getOriginatingSystemReference()
        );

        String originatingSystemReference =
                payment.getOriginatingSystemReference();

        if (originatingSystemReference == null
                || originatingSystemReference.isBlank()) {
            return Optional.empty();
        }

        Optional<PaymentRecord> existingPayment =
                paymentRepository.findByOriginatingSystemReference(
                        originatingSystemReference
                );

        existingPayment.ifPresent(record ->
                log.info(
                        "Business duplicate detected. Existing payment ID: {}",
                        record.paymentId()
                )
        );

        return existingPayment;
    }

    @Override
    public boolean isApplicable(ApplicableWrapper applicableWrapper) {
        return PaymentMethod.DIRECT_DEBIT.equals(
                applicableWrapper.getPaymentMethod()
        );
    }
}