package com.neo.payments.hub.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.neo.payments.hub.business.idempotency.IdempotentExecutor;
import com.neo.payments.hub.business.service.*;
import com.neo.payments.hub.contract.idempotency.IdempotentOperation;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateRequest;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateResponse;
import com.neo.payments.hub.contract.payment.PaymentDTO;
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

/**
 * Program Control Flow
  * Step1 - Receive payload (PaymentDTO) in PaymentController
 * Step2 - Call createPayment(PaymentDTO paymentDTO) in PaymentWorkflowService
 * Step3 - Map PaymentDTO to Payment
 * Step4 - Call dispatch() in AbstractPaymentWorkflow
 * Step5 - Call processPayment method in AbstractPaymentWorkflow
 * Step6 - Store data into PAYMENT table
 * step7 - Call afterPaymentSaved method in DirectDebitPaymentService
 * Step8 - Store DirectDebitPayment details into DIRECT_DEBIT_PAYMENT table
 * Step9 - savePaymentDocument (generated pain.008.xml) into PAYMENT_DOCUMENT table
 * Step10 - save event in DB (BANK_SUBMISSION_OUTBOX table) so BankSubmissionOutboxPublisher can fetch and publish to kafka topic (BANK-SUBMISSION-REQUESTED)
 * Step 11 - Poll DB using @Scheduled and publish event to kafka topic and update BANK_SUBMISSION_OUTBOX table -
 *              outboxRepository.markAsPublished(outboxEvent.outboxId()) - BankSubmissionOutboxPublisher.java

 * Consumer side:
 * Step12 - Consume event and save in KAFKA_INBOX table if already not processed (BankSubmissionConsumer.java)
 * Step13 - Validate event and save into BANK_SUBMISSION table (BankSubmissionService.java)
 * Step14 - Poll DB using @Scheduled, findPendingSubmissions, and call bankSubmissionProcessor.submit(submission) (BankSubmissionWorker.java)
 * Step15. Call bankSubmissionClient.submit(
 *                     submission.paymentId(),
 *                     submission.pain008Xml(),
 *                     submission.idempotencyKey())
 * Step16 - Make REST API call to bank bankRestClient.post() - ThirdPartyBankSubmissionClient.java
 * Step17 - UPDATE BANK_SUBMISSION table - (BankSubmissionStatusService.java)
 * Step18 - UPDATE PAYMENT table with payment_status
 */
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
            @Valid @RequestBody PaymentDTO paymentDTO,
            @RequestHeader(value = CLIENT_ID_HEADER, required = false) String clientId,
            @RequestHeader(value = IDEMPOTENCY_KEY_HEADER, required = false) String idempotencyKey,
            Authentication authentication
            ) {

        String idempotencyClientId = authentication.getName() + ":" + clientId;

        Object requestAsReceived = objectMapper.valueToTree(paymentDTO);

        IdempotencyOutcome<Payment> idempotencyOutcome = idempotentExecutor.execute(
                idempotencyClientId,
                idempotencyKey,
                IdempotentOperation.CREATE_PAYMENT_INSTRUCTION,
                requestAsReceived,
                () -> paymentWorkflowService.createPayment(paymentDTO),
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