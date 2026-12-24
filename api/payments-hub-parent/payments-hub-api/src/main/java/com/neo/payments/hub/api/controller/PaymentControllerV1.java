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
 * Step16 - Make REST API call to bank application bankRestClient.post() - ThirdPartyBankSubmissionClient.java
 * Step17 - UPDATE BANK_SUBMISSION table - (BankSubmissionStatusService.java)
 * Step18 - UPDATE PAYMENT table with payment_status
 */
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

        log.info("event=PAYMENT_REQUEST_RECEIVED");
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