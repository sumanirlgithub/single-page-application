package com.neo.payments.hub.business.validator;

import com.neo.payments.hub.contract.payment.DirectDebitPaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class DirectDebitPaymentValidator implements  PaymentValidator<PaymentDTO> {

    @Override
    public void validatePayment(PaymentDTO payment) {
        log.info("start applying DirectDebitPayment validation logic here....");
    }

    @Override
    public boolean isApplicable(ApplicableWrapper applicableWrapper) {
        return PaymentMethod.DIRECT_DEBIT.equals(applicableWrapper.getPaymentMethod()) ||
                PaymentMethod.FLEXIBLE_DIRECT_DEBIT.equals(applicableWrapper.getPaymentMethod());
    }
}
