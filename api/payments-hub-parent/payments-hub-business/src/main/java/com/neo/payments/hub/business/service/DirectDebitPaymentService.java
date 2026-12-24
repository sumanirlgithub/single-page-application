
package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.processor.PaymentProcessor;
import com.neo.payments.hub.business.processor.PaymentProcessorManager;
import com.neo.payments.hub.business.strategy.bankaccount.BankAccountLookupManager;
import com.neo.payments.hub.business.strategy.bankaccount.BankAccountLookupStrategy;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.DirectDebitPayment;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentDocument;
import com.neo.payments.hub.model.payment.PaymentProcessingResult;

import com.neo.payments.hub.model.submission.BankSubmissionOutboxEvent;
import com.neo.payments.hub.model.web.Environment;

import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import com.neo.payments.hub.persistence.payment.PaymentDocumentRepository;
import com.neo.payments.hub.persistence.payment.PaymentRepository;
import com.neo.payments.hub.persistence.strategy.PaymentDetailsRepository;
import com.neo.payments.hub.persistence.strategy.PaymentPersistenceManager;
import com.neo.payments.hub.persistence.submission.BankSubmissionOutboxRepository;

import lombok.extern.slf4j.Slf4j;

import org.slf4j.MDC;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class DirectDebitPaymentService
        extends AbstractPaymentWorkflow<DirectDebitPayment> {

    private static final String CLIENT_CONTEXT = "REVENUE";

    private static final String PAYMENT_DOCUMENT_TYPE =
            "PAIN.008.001.02";

    private static final String PAYMENT_DOCUMENT_STATUS =
            "GENERATED";

    private static final String OUTBOX_EVENT_TYPE =
            "BANK_SUBMISSION_REQUESTED";

    private static final String OUTBOX_EVENT_STATUS =
            "PENDING";

    private final PaymentDocumentRepository paymentDocumentRepository;
    private final BankSubmissionOutboxRepository bankSubmissionOutboxRepository;
    private final PaymentPersistenceManager paymentPersistenceManager;
    private final BankAccountLookupManager bankAccountLookupManager;

    private final PaymentProcessorManager paymentProcessorManager;

    public DirectDebitPaymentService(
            PaymentProcessorManager paymentProcessorManager,
            PaymentRepository paymentRepository,
            PaymentWorkflowTransaction paymentWorkflowTransaction,
            PaymentDocumentRepository paymentDocumentRepository,
            BankSubmissionOutboxRepository bankSubmissionOutboxRepository,
            PaymentPersistenceManager paymentPersistenceManager,
            BankAccountLookupManager bankAccountLookupManager) {

        super(paymentRepository, paymentWorkflowTransaction);

        this.paymentProcessorManager = paymentProcessorManager;
        this.paymentDocumentRepository = paymentDocumentRepository;
        this.bankSubmissionOutboxRepository = bankSubmissionOutboxRepository;
        this.paymentPersistenceManager = paymentPersistenceManager;
        this.bankAccountLookupManager = bankAccountLookupManager;
    }
    @Override
    protected Class<DirectDebitPayment> paymentType() {
        return DirectDebitPayment.class;
    }

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.DIRECT_DEBIT.equals(paymentMethod);
    }

    @Override
    protected PaymentProcessingResult processPaymentSpecific(DirectDebitPayment payment, Environment environment) {
        var processor = paymentProcessorManager.getRelevantProcessor(environment);
        return processor.process(payment);
    }


    @Override
    protected DirectDebitPayment preparePayment(
            DirectDebitPayment payment,
            Environment environment) {

        log.info("event=MANDATE_LOOKUP_STARTED paymentId={}", payment.getPaymentId());
        BankAccountLookupStrategy strategy = bankAccountLookupManager.getStrategy(environment);
        var bankAccount = strategy.getBankAccount(payment.getIdUmr());
        return payment.withBankAccount(bankAccount);
    }

    @Override
    protected Optional<DirectDebitPayment> findExistingPayment(
            DirectDebitPayment payment) {

        return resolveExistingPayment(payment);
    }

    @Override
    protected Optional<DirectDebitPayment> handleDuplicateOnSave(
            DirectDebitPayment payment) {

        return resolveExistingPayment(payment);
    }

    private Optional<DirectDebitPayment> resolveExistingPayment(
            DirectDebitPayment payment) {

        try {
            Optional<Payment> existingPayment =
                    paymentRepository.findCompletePaymentByOriginatingSystemReference(
                            payment.getOriginatingSystemReference()
                    );

            return existingPayment.flatMap(existing ->
                    existing instanceof DirectDebitPayment directDebitPayment
                            ? Optional.of(directDebitPayment)
                            : Optional.empty()
            );

        }
        catch (BadSqlGrammarException exception) {

            log.error("SQL error: {}",
                    Objects.requireNonNull(exception.getSQLException()).getMessage());

            log.error("SQL state: {}",
                    exception.getSQLException().getSQLState());

            log.error("SQL error code: {}",
                    exception.getSQLException().getErrorCode());

            throw exception;
        }
    }

    @Override
    protected void afterPaymentSaved(
            DirectDebitPayment payment,
            PaymentProcessingResult processingResult) {

        log.info("event=DIRECT_DEBIT_SAVING_PROCESSING_STARTED");

        Instant now = Instant.now();
        saveDirectDebitDetails(payment);
        // save generated xml into db
        savePaymentDocument(payment, processingResult, now);
        // save event in producer side db (BANK_SUBMISSION_OUTBOX table) so schedular service can fetch and publish to kafka topic
        saveBankSubmissionOutboxEvent(payment, processingResult, now);
        log.info( "Direct debit payment details saved successfully. paymentId={}", payment.getPaymentId());
    }

    private void saveDirectDebitDetails(DirectDebitPayment payment) {

        PaymentDetailsRepository repository =
                paymentPersistenceManager.getRelevantRepository(
                        payment.getPaymentMethod()
                );

        repository.save(payment);
    }

    private void savePaymentDocument(
            DirectDebitPayment payment,
            PaymentProcessingResult processingResult,
            Instant now) {

        log.info("Saving generated pain.008 xml. paymentId={}", payment.getPaymentId());
        PaymentDocument document = new PaymentDocument(
                null,
                payment.getPaymentId(),
                PAYMENT_DOCUMENT_TYPE,
                processingResult.generatedDocument(),
                PAYMENT_DOCUMENT_STATUS,
                now
        );

        paymentDocumentRepository.save(document);
    }

    private void saveBankSubmissionOutboxEvent(
            DirectDebitPayment payment,
            PaymentProcessingResult processingResult,
            Instant now) {
        log.info("Saving outbox event. paymentId={}", payment.getPaymentId());
        BankSubmissionOutboxEvent outboxEvent =
                new BankSubmissionOutboxEvent(
                        null,
                        MDC.get("correlationId"),
                        payment.getPaymentId(),
                        OUTBOX_EVENT_TYPE,
                        OUTBOX_EVENT_STATUS,
                        0,
                        processingResult.generatedDocument(),
                        now,
                        null
                );

        bankSubmissionOutboxRepository.save(outboxEvent);
    }
}
