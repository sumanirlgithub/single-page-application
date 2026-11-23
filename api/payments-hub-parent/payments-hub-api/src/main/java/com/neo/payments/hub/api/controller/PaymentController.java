package com.neo.payments.hub.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neo.payments.hub.business.idempotency.IdempotentExecutor;
import com.neo.payments.hub.business.service.*;
import com.neo.payments.hub.contract.idempotency.IdempotentOperation;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateRequest;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateResponse;
import com.neo.payments.hub.contract.payment.PaymentRequest;
import com.neo.payments.hub.contract.payment.PaymentResponse;
import com.neo.payments.hub.model.idempotency.IdempotencyOutcome;
import com.neo.payments.hub.model.payment.Payment;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

import static com.neo.payments.hub.model.constant.Constants.CLIENT_ID_HEADER;
import static com.neo.payments.hub.model.constant.Constants.IDEMPOTENCY_KEY_HEADER;

@RestController
@RequestMapping("/payment")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentStatusUpdateService paymentStatusUpdateService;
    private final PaymentWorkflowService paymentWorkflowService;
    private final PaymentQueryService paymentQueryService;
    private final IdempotentExecutor idempotentExecutor;
    private final ObjectMapper objectMapper;
    private final PaymentResponseMappingService paymentResponseMappingService;

    @PostMapping("/submit")
    public ResponseEntity<PaymentResponse> createPayment(
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader(value = CLIENT_ID_HEADER, required = false) String clientId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            Authentication authentication
            ) {

        String idempotencyClientId = authentication.getName() + ":" + clientId;

        Object requestAsReceived = objectMapper.valueToTree(request);

        IdempotencyOutcome<Payment> idempotencyOutcome = idempotentExecutor.execute(
                idempotencyClientId,
                idempotencyKey,
                IdempotentOperation.CREATE_PAYMENT_INSTRUCTION,
                requestAsReceived,
                () -> paymentWorkflowService.createPayment(
                        request,
                        request.paymentMethod(),
                        request.submissionId()
                ),
                Payment::getPaymentId,
                paymentId -> load(paymentQueryService, paymentId)

        );

        PaymentResponse response = paymentResponseMappingService.toResponse(idempotencyOutcome.result());

        return ResponseEntity.status(
                idempotencyOutcome.wasReplayed() ? HttpStatus.OK : HttpStatus.CREATED
        ).body(response);
    }

    @PatchMapping("/status")
    public ResponseEntity<BulkPaymentStatusUpdateResponse> updatePaymentStatuses(
            @Valid @RequestBody BulkPaymentStatusUpdateRequest request) {

        BulkPaymentStatusUpdateResponse response =
                paymentStatusUpdateService.updatePaymentStatuses(request);

        return ResponseEntity.ok(response);
    }

    private Optional<Payment> load(PaymentQueryService paymentQueryService, String paymentId) {
        return Optional.ofNullable(paymentQueryService.getPaymentById(paymentId));
    }
}