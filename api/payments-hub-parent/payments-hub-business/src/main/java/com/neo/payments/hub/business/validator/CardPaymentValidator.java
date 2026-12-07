package com.neo.payments.hub.business.validator;

import com.neo.payments.hub.contract.enums.ErrorMessages;
import com.neo.payments.hub.contract.exception.PaymentsHubServiceException;
import com.neo.payments.hub.contract.payment.DirectDebitPaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class CardPaymentValidator implements  PaymentValidator<DirectDebitPaymentDTO> {

    @Override
    public void validatePayment(DirectDebitPaymentDTO payment) {
        throw new PaymentsHubServiceException(ErrorMessages.ACTION_NOT_SUPPORTED.getErrorCode(), ErrorMessages.ACTION_NOT_SUPPORTED.getErrorDesc());
    }

    @Override
    public boolean isApplicable(ApplicableWrapper applicableWrapper) {
        return PaymentMethod.CARD.equals(applicableWrapper.getPaymentMethod());
    }
}
