package com.neo.payments.hub.business.bank.submission.validation;


import com.neo.payments.hub.model.submission.BankSubmission;
import lombok.experimental.UtilityClass;
import org.springframework.util.StringUtils;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;

@UtilityClass
public class Pain008SubmissionValidator {

    private static final String EXPECTED_ROOT_ELEMENT =
            "Document";

    private static final String PAIN008_NAMESPACE =
            "urn:iso:std:iso:20022:tech:xsd:pain.008.001.02";

    public void validate(BankSubmission submission) {

        if (submission == null) {
            throw new IllegalArgumentException(
                    "Bank submission must not be null"
            );
        }

        validatePaymentId(submission);
        validateSubmissionId(submission);
        validateIdempotencyKey(submission);
        validatePain008Xml(submission.pain008Xml());
    }

    private void validatePaymentId(BankSubmission submission) {

        if (!StringUtils.hasText(submission.paymentId())) {
            throw new IllegalArgumentException(
                    "Payment ID must not be blank"
            );
        }
    }

    private void validateSubmissionId(BankSubmission submission) {

        if (submission.submissionId() == null) {
            throw new IllegalArgumentException(
                    "Submission ID must not be null"
            );
        }
    }

    private void validateIdempotencyKey(BankSubmission submission) {

        if (!StringUtils.hasText(submission.idempotencyKey())) {
            throw new IllegalArgumentException(
                    "Idempotency key must not be blank"
            );
        }
    }

    private void validatePain008Xml(String pain008Xml) {

        if (!StringUtils.hasText(pain008Xml)) {
            throw new IllegalArgumentException(
                    "PAIN.008 XML must not be blank"
            );
        }

        try {
            DocumentBuilderFactory factory =
                    DocumentBuilderFactory.newInstance();

            factory.setNamespaceAware(true);

            // Prevent XXE attacks and external entity resolution.
            factory.setFeature(
                    XMLConstants.FEATURE_SECURE_PROCESSING,
                    true
            );

            factory.setFeature(
                    "http://apache.org/xml/features/disallow-doctype-decl",
                    true
            );

            factory.setFeature(
                    "http://xml.org/sax/features/external-general-entities",
                    false
            );

            factory.setFeature(
                    "http://xml.org/sax/features/external-parameter-entities",
                    false
            );

            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            Document document = factory
                    .newDocumentBuilder()
                    .parse(new InputSource(
                            new StringReader(pain008Xml)
                    ));

            validateRootElement(document);

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    "Invalid PAIN.008 XML document",
                    exception
            );
        }
    }

    private void validateRootElement(Document document) {

        if (document.getDocumentElement() == null) {
            throw new IllegalArgumentException(
                    "PAIN.008 XML root element is missing"
            );
        }

        String rootElement =
                document.getDocumentElement().getLocalName();

        String namespace =
                document.getDocumentElement().getNamespaceURI();

        if (!EXPECTED_ROOT_ELEMENT.equals(rootElement)) {
            throw new IllegalArgumentException(
                    "Invalid PAIN.008 root element: " + rootElement
            );
        }

        if (!PAIN008_NAMESPACE.equals(namespace)) {
            throw new IllegalArgumentException(
                    "Invalid PAIN.008 namespace: " + namespace
            );
        }
    }
}
