package com.neo.payments.hub.business.mapper.payment;

import com.neo.payments.hub.contract.payment.CardPaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.model.payment.Payment;

import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class CardPaymentMapper implements PaymentMapper {

    @Override
    public boolean isApplicable(PaymentDTO paymentDTO) {
        return paymentDTO instanceof CardPaymentDTO;
    }

    @Override
    public Payment toDomain(PaymentDTO paymentDTO, String paymentId, Instant now) {
        
        CardPaymentDTO cardPaymentDTO = (CardPaymentDTO) paymentDTO;

        // Map CardPaymentRequest to CardPayment
        return null;

    }

}