package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.processor.PaymentProcessorManager;
import com.neo.payments.hub.business.strategy.bankaccount.BankAccountLookupManager;
import com.neo.payments.hub.business.strategy.bankaccount.BankAccountLookupStrategy;
import com.neo.payments.hub.contract.enums.ErrorMessages;
import com.neo.payments.hub.contract.exception.PaymentsHubServiceException;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.bankaccount.BankAccount;
import com.neo.payments.hub.model.payment.DirectDebitPayment;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentDocument;
import com.neo.payments.hub.model.payment.PaymentProcessingResult;
import com.neo.payments.hub.model.web.Environment;
import com.neo.payments.hub.model.submission.BankSubmissionOutboxEvent;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import com.neo.payments.hub.persistence.payment.PaymentDocumentRepository;
import com.neo.payments.hub.persistence.payment.PaymentRepository;
import com.neo.payments.hub.persistence.strategy.PaymentPersistence;
import com.neo.payments.hub.persistence.strategy.PaymentPersistenceStrategyManager;
import com.neo.payments.hub.persistence.submission.BankSubmissionOutboxRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
@Slf4j
public class DirectDebitPaymentService extends AbstractPaymentWorkflow<DirectDebitPayment> {

    private static final String PAYMENT_DOCUMENT_TYPE = "PAIN.008.001.02";
    private static final String PAYMENT_DOCUMENT_STATUS = "GENERATED";

    private static final String OUTBOX_EVENT_TYPE =
            "BANK_SUBMISSION_REQUESTED";

    private static final String OUTBOX_EVENT_STATUS = "PENDING";

    private final PaymentDocumentRepository paymentDocumentRepository;
    private final BankSubmissionOutboxRepository bankSubmissionOutboxRepository;
    private final PaymentPersistenceStrategyManager paymentPersistenceStrategyManager;
    private final BankAccountLookupManager bankAccountLookupManager;

    public DirectDebitPaymentService(
            PaymentProcessorManager paymentProcessorManager,
            PaymentRepository paymentRepository,
            PaymentDocumentRepository paymentDocumentRepository,
            BankSubmissionOutboxRepository bankSubmissionOutboxRepository,
            PaymentPersistenceStrategyManager paymentPersistenceStrategyManager,
            BankAccountLookupManager bankAccountLookupManager) {

        super(paymentProcessorManager, paymentRepository);

        this.paymentDocumentRepository = paymentDocumentRepository;
        this.bankSubmissionOutboxRepository = bankSubmissionOutboxRepository;
        this.paymentPersistenceStrategyManager = paymentPersistenceStrategyManager;
        this.bankAccountLookupManager = bankAccountLookupManager;
    }

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.DIRECT_DEBIT.equals(paymentMethod);
    }

    @Override
    protected Class<DirectDebitPayment> paymentType() {
        return DirectDebitPayment.class;
    }

    /*
     * Direct-debit-specific preparation.
     */
    @Override
    protected DirectDebitPayment preparePayment(
            DirectDebitPayment payment,
            Environment environment) {

        BankAccountLookupStrategy bankAccountLookupStrategy =
                bankAccountLookupManager.getStrategy(environment);

        BankAccount bankAccount =
                bankAccountLookupStrategy.getBankAccount(
                        payment.getIdUmr()
                );

        return payment.withBankAccount(bankAccount);
    }

    /*
     * Find an existing payment using the repository JOIN query.
     */
    @Override
    protected Optional<DirectDebitPayment> findExistingPayment(
            DirectDebitPayment payment) {

        return resolveExistingPaymentUsingJoinQuery(payment);
    }

    /*
     * Handle a concurrent duplicate insert.
     */
    @Override
    protected Optional<DirectDebitPayment> handleDuplicateOnSave(
            DirectDebitPayment payment) {

        log.warn(
                "Duplicate key encountered while saving payment. "
                        + "paymentId={}, originatingSystemReference={}",
                payment.getPaymentId(),
                payment.getOriginatingSystemReference()
        );
        return resolveExistingPaymentUsingJoinQuery(payment);
    }

    private Optional<DirectDebitPayment> resolveExistingPaymentUsingJoinQuery(
            DirectDebitPayment payment) {

        Optional<Payment> existingPayment =
                paymentRepository.findCompletePaymentByOriginatingSystemReference(
                        payment.getOriginatingSystemReference()
                );

        return existingPayment
                .filter(DirectDebitPayment.class::isInstance)
                .map(DirectDebitPayment.class::cast);
    }

    /*
     * Save direct-debit-specific details, generated document
     * and bank submission outbox event after the main payment is saved.
     */
    @Override
    protected void afterPaymentSaved(
            DirectDebitPayment payment,
            PaymentProcessingResult processingResult) {

        saveDirectDebitDetails(payment);

        Instant now = Instant.now();

        savePaymentDocument(payment, processingResult, now);

        saveBankSubmissionOutboxEvent(payment, processingResult, now);

        log.info(
                "Direct debit payment details, document and outbox event saved. "
                        + "paymentId={}",
                payment.getPaymentId()
        );
    }

    private void saveDirectDebitDetails(DirectDebitPayment payment) {

        PaymentPersistence<Payment> persistenceStrategy =
                paymentPersistenceStrategyManager.getTypedPersistence(new ApplicableWrapper(payment.getPaymentMethod(), "REVENUE"));
        //persistenceStrategy.savePayment(payment);
        persistenceStrategy.save(payment);
    }

    private void savePaymentDocument(
            DirectDebitPayment payment,
            PaymentProcessingResult processingResult,
            Instant now) {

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

        BankSubmissionOutboxEvent outboxEvent =
                new BankSubmissionOutboxEvent(
                        null,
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