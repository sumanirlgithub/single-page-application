package com.neo.payments.hub.business.validator;

import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import com.neo.payments.hub.persistence.strategy.PaymentPersistence;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentValidatorManager {

    private final List<PaymentValidator<PaymentDTO>> paymentValidatorList;

    public PaymentValidator<PaymentDTO> getRelevantValidator(ApplicableWrapper applicableWrapper) {

        List<PaymentValidator<PaymentDTO>> paymentValidators = paymentValidatorList.stream()
                .filter(paymentValidator -> paymentValidator.isApplicable(applicableWrapper))
                .toList();

        if (CollectionUtils.isNotEmpty(paymentValidators)) {
            return paymentValidators.getFirst();
        }
        return null;
    }

}
