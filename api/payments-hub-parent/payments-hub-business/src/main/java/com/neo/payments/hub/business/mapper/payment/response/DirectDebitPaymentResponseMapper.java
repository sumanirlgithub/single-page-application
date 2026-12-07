
package com.neo.payments.hub.business.mapper.payment.response;

import com.neo.payments.hub.contract.payment.DirectDebitPaymentResponse;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.contract.payment.PaymentResponse;
import com.neo.payments.hub.model.payment.DirectDebitPayment;
import com.neo.payments.hub.model.payment.Payment;
import org.springframework.stereotype.Component;

@Component
public class DirectDebitPaymentResponseMapper extends AbstractPaymentResponseMapper {

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.DIRECT_DEBIT == paymentMethod;
    }

    @Override
    public PaymentResponse toResponse(Payment payment) {

        if (!(payment instanceof DirectDebitPayment directDebitPayment)) {
            throw new IllegalArgumentException(
                    "Expected DirectDebitPayment but received: "
                            + (payment == null
                            ? "null"
                            : payment.getClass().getSimpleName())
            );
        }

        DirectDebitPaymentResponse response = new DirectDebitPaymentResponse();

        // Map common payment properties
        mapCommonProperties(payment, response);

        // Map direct debit specific properties
        response.setIdUmr(directDebitPayment.getIdUmr());
        response.setDebtorName(directDebitPayment.getDebtorName());
        String strippedIban = directDebitPayment.getDebtorIban();
        strippedIban = "xxxx-xxxx-xxxx-xxxx-xx-" + strippedIban.substring(strippedIban.length()-4);
        response.setDebtorIban(strippedIban);
        response.setDebtorBic(directDebitPayment.getDebtorBic());

        response.setCreditorName(directDebitPayment.getCreditorName());
        response.setCreditorId(directDebitPayment.getCreditorId());
        response.setCreditorIban(directDebitPayment.getCreditorIban());
        response.setCreditorBic(directDebitPayment.getCreditorBic());


        //response.setMandateSignatureDate(
        //        directDebitPayment.getMandateSignatureDate()
        //);
        response.setSequenceType(directDebitPayment.getSequenceType());

        return response;
    }
}
