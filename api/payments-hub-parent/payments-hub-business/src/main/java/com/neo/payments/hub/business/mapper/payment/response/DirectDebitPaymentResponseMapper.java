package com.neo.payments.hub.business.mapper.payment.response;

import com.neo.payments.hub.contract.payment.DirectDebitPaymentResponse;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.contract.payment.PaymentResponse;
import com.neo.payments.hub.model.payment.DirectDebitPayment;
import com.neo.payments.hub.model.payment.Payment;
import org.springframework.stereotype.Component;

@Component
public class DirectDebitPaymentResponseMapper implements PaymentResponseMapper {

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.DIRECT_DEBIT == paymentMethod;
    }

    @Override
    public PaymentResponse toResponse(Payment payment) {

        if (!(payment instanceof DirectDebitPayment directDebitPayment)) {
            throw new IllegalArgumentException(
                    "Expected DirectDebitPayment but received: "
                            + payment.getClass().getSimpleName()
            );
        }

        return new DirectDebitPaymentResponse(
                directDebitPayment.getOriginatingSystemReference(),
                directDebitPayment.getIdInternal(),
                directDebitPayment.getPaymentId(),
                directDebitPayment.getSubmissionId(),
                directDebitPayment.getAmountRemit(),
                directDebitPayment.getCurrency(),
                directDebitPayment.getPaymentDate(),
                directDebitPayment.getPaymentAction(),
                directDebitPayment.getPaymentMethod(),
                directDebitPayment.getPaymentStatus(),
                directDebitPayment.getDebtorName(),
                directDebitPayment.getDebtorIban(),
                directDebitPayment.getDebtorBic(),
                directDebitPayment.getCreditorName(),
                directDebitPayment.getCreditorId(),
                directDebitPayment.getCreditorIban(),
                directDebitPayment.getCreditorBic(),
                directDebitPayment.getMandateId(),
                directDebitPayment.getIdUmr(),
                directDebitPayment.getMandateSignatureDate(),
                directDebitPayment.getSequenceType(),
                directDebitPayment.getCreatedAt(),
                directDebitPayment.getUpdatedAt()
        );
    }
}