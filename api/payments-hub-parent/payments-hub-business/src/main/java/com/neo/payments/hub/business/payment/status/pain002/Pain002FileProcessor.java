package com.neo.payments.hub.business.payment.status.pain002;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.List;

import javax.xml.parsers.ParserConfigurationException;

import org.xml.sax.SAXException;

@Service
@RequiredArgsConstructor
public class Pain002FileProcessor {

    private final Pain002Parser pain002Parser;
    private final PaymentStatusService paymentStatusService;

    public void process(File file) {

        try {
            List<TransactionStatus> transactionStatuses = pain002Parser.parse(file);

            for (TransactionStatus transactionStatus : transactionStatuses) {

                paymentStatusService.updatePaymentStatus(transactionStatus);
            }

        } catch (IOException
                 | SAXException
                 | ParserConfigurationException exception) {

            throw new IllegalStateException(
                    "Failed to process PAIN.002 file: " + file.getName(),
                    exception
            );
        }
    }
}