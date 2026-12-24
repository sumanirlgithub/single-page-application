package com.neo.payments.hub.business.payment.status.pain002;

import com.neo.payments.hub.business.service.PaymentStatusUpdateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.ParserConfigurationException;

import org.xml.sax.SAXException;

@Service
@Slf4j
@RequiredArgsConstructor
public class Pain002FileProcessor {

    private final Pain002Parser pain002Parser;
    private final PaymentStatusUpdateService paymentStatusService;

    public Pain002FileProcessingResult process(File file) {

        List<TransactionStatus> transactionStatuses;

        try {
            transactionStatuses = pain002Parser.parse(file);

        } catch (IOException
                 | SAXException
                 | ParserConfigurationException exception) {

            throw new IllegalStateException(
                    "Failed to parse PAIN.002 file: " + file.getName(),
                    exception
            );
        }

        List<Pain002TransactionFailure> failures = new ArrayList<>();

        int successfulTransactions = 0;

        for (TransactionStatus transactionStatus : transactionStatuses) {

            try {
                paymentStatusService.updateStatus(transactionStatus);
                successfulTransactions++;

            } catch (RuntimeException exception) {

                Pain002TransactionFailure failure =
                        new Pain002TransactionFailure(
                                transactionStatus.paymentId(),
                                transactionStatus.transactionStatus(),
                                exception.getMessage()
                        );

                failures.add(failure);

                log.error(
                        "Failed to process PAIN.002 transaction. Payment ID: {}, Bank status: {}",
                        transactionStatus.paymentId(),
                        transactionStatus.transactionStatus(),
                        exception
                );
            }
        }

        Pain002FileProcessingResult result =
                new Pain002FileProcessingResult(
                        transactionStatuses.size(),
                        successfulTransactions,
                        failures.size(),
                        List.copyOf(failures)
                );

        log.info(
                "PAIN.002 file processing completed. File: {}, Total: {}, Successful: {}, Failed: {}",
                file.getName(),
                result.totalTransactions(),
                result.successfulTransactions(),
                result.failedTransactions()
        );

        return result;
    }
}