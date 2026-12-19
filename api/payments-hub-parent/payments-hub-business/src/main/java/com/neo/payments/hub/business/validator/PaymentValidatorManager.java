package com.neo.payments.hub.business.validator;

import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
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

        if (paymentValidators.isEmpty()) {
            throw new IllegalStateException(
                    "No applicable implementation found for " + applicableWrapper
            );
        }

        if (paymentValidators.size() > 1) {
            throw new IllegalStateException(
                    "Multiple applicable implementations found for " + applicableWrapper
            );
        }

        return paymentValidators.getFirst();
    }

}
