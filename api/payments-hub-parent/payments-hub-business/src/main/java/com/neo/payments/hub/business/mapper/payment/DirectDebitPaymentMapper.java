package com.neo.payments.hub.business.mapper.payment;

import com.neo.payments.hub.contract.payment.DirectDebitPaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentStatus;
import com.neo.payments.hub.model.payment.DirectDebitPayment;
import com.neo.payments.hub.model.payment.Payment;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Component
public class DirectDebitPaymentMapper implements PaymentMapper {

    @Override
    public boolean isApplicable(PaymentDTO paymentDTO) {
        return paymentDTO instanceof DirectDebitPaymentDTO;
    }

    @Override
    public Payment toDomain(
            PaymentDTO paymentDTO,
            String paymentId,
            Instant now) {

        DirectDebitPaymentDTO directDebitPaymentDTO =
                (DirectDebitPaymentDTO) paymentDTO;

        String submissionId = UUID.randomUUID().toString().replace("-", "");

        return new DirectDebitPayment(
                paymentId,
                submissionId,
                directDebitPaymentDTO.getAmountRemit(),
                directDebitPaymentDTO.getCurrency(),
                directDebitPaymentDTO.getIdInternal(),
                directDebitPaymentDTO.getPaymentAction(),
                PaymentStatus.RECEIVED,
                directDebitPaymentDTO.getOriginatingSystemReference(),
                directDebitPaymentDTO.getRequestedCollectionDate(),
                LocalDate.now(),
                directDebitPaymentDTO.getRejectedDate(),
                directDebitPaymentDTO.getCreditedDate(),
                now,
                now,
                directDebitPaymentDTO.getDebtorName(),
                directDebitPaymentDTO.getDebtorIban(),
                directDebitPaymentDTO.getDebtorBic(),
                directDebitPaymentDTO.getCreditorName(),
                directDebitPaymentDTO.getCreditorId(),
                directDebitPaymentDTO.getCreditorIban(),
                directDebitPaymentDTO.getCreditorBic(),
                directDebitPaymentDTO.getIdUmr(),
                directDebitPaymentDTO.getSequenceType()
        );
    }
}