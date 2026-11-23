package com.neo.payments.hub.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neo.payments.hub.business.idempotency.IdempotentExecutor;
import com.neo.payments.hub.business.service.PaymentQueryService;
import com.neo.payments.hub.business.service.PaymentResponseMappingService;
import com.neo.payments.hub.business.service.PaymentStatusUpdateService;
import com.neo.payments.hub.business.service.PaymentWorkflowService;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateRequest;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateResponse;
import com.neo.payments.hub.contract.payment.PaymentRequest;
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
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader(value = CLIENT_ID_HEADER, required = false) String clientId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            Authentication authentication
            ) {

        Payment payment = paymentWorkflowService.createPayment(
                request,
                request.paymentMethod(),
                request.submissionId());

        PaymentResponse response = paymentResponseMappingService.toResponse(payment);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/status")
    public ResponseEntity<BulkPaymentStatusUpdateResponse> updatePaymentStatuses(
            @Valid @RequestBody BulkPaymentStatusUpdateRequest request) {

        BulkPaymentStatusUpdateResponse response =
                paymentStatusUpdateService.updatePaymentStatuses(request);

        return ResponseEntity.ok(response);
    }

}