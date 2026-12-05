package com.neo.payments.hub.api.controller;

import com.neo.payments.hub.api.util.ResponseUtils;
import com.neo.payments.hub.business.service.PaymentResponseMappingService;
import com.neo.payments.hub.business.service.PaymentStatusUpdateService;
import com.neo.payments.hub.business.service.PaymentWorkflowService;
import com.neo.payments.hub.contract.RestAPIResponse;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateRequest;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateResponse;
import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.contract.payment.PaymentResponse;
import com.neo.payments.hub.model.payment.Payment;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import static com.neo.payments.hub.model.constant.Constants.CLIENT_ID_HEADER;
import static com.neo.payments.hub.model.constant.Constants.IDEMPOTENCY_KEY_HEADER;

@RestController
@RequestMapping("/payment/v1")
@RequiredArgsConstructor
@Slf4j
public class PaymentControllerV1 {

    private final PaymentStatusUpdateService paymentStatusUpdateService;
    private final PaymentWorkflowService paymentWorkflowService;
    private final PaymentResponseMappingService paymentResponseMappingService;

    @PostMapping("/submit")
    public ResponseEntity<RestAPIResponse<PaymentResponse>> createPayment(
            @Valid @RequestBody PaymentDTO paymentDTO,
            @RequestHeader(value = CLIENT_ID_HEADER, required = false) String clientId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            Authentication authentication) {

        Payment payment = paymentWorkflowService.createPayment(paymentDTO);

        log.info("Payment Created Successfully");
        PaymentResponse response = paymentResponseMappingService.toResponse(payment);
        return ResponseEntity.status(HttpStatus.CREATED).body(ResponseUtils.success(response, "Payment successfully submitted"));
    }

    @PatchMapping("/status")
    public ResponseEntity<BulkPaymentStatusUpdateResponse> updatePaymentStatuses(
            @Valid @RequestBody BulkPaymentStatusUpdateRequest request) {

        BulkPaymentStatusUpdateResponse response =
                paymentStatusUpdateService.updatePaymentStatuses(request);

        return ResponseEntity.ok(response);
    }

}