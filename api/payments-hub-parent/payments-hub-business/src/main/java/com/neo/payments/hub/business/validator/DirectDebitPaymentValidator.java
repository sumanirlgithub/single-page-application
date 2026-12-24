package com.neo.payments.hub.business.validator;

import com.neo.payments.hub.contract.enums.ErrorMessages;
import com.neo.payments.hub.contract.exception.PaymentsHubServiceException;
import com.neo.payments.hub.contract.payment.DirectDebitPaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cglib.core.Local;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
@Slf4j
public class DirectDebitPaymentValidator implements  PaymentValidator<PaymentDTO> {

    @Override
    public void validatePayment(PaymentDTO paymentDTO) {
        log.info("Validating direct debit payment submission for payment method: {}", paymentDTO.getPaymentMethod());
        // Validate - Credited Date should not be a future date
        if (paymentDTO.getCreditedDate() != null && paymentDTO.getCreditedDate().isAfter(LocalDate.now())) {
            throw new PaymentsHubServiceException(ErrorMessages.INVALID_CREDITED_DATE.getErrorCode(), ErrorMessages.INVALID_CREDITED_DATE.getErrorDesc());
        }
    }

    @Override
    public boolean isApplicable(ApplicableWrapper applicableWrapper) {
        return PaymentMethod.DIRECT_DEBIT.equals(applicableWrapper.getPaymentMethod()) ||
                PaymentMethod.FLEXIBLE_DIRECT_DEBIT.equals(applicableWrapper.getPaymentMethod());
    }
}
