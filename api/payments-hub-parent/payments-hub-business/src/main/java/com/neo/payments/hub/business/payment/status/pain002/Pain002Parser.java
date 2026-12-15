package com.neo.payments.hub.business.payment.status.pain002;

import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class Pain002Parser {

    public List<TransactionStatus> parse(File file)
            throws IOException, SAXException, ParserConfigurationException {

        DocumentBuilderFactory factory =
                DocumentBuilderFactory.newInstance();

        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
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

        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

        DocumentBuilder builder = factory.newDocumentBuilder();

        Document document = builder.parse(file);
        document.getDocumentElement().normalize();

        NodeList transactionNodes =
                document.getElementsByTagNameNS("*", "TxInfAndSts");

        List<TransactionStatus> transactionStatuses =
                new ArrayList<>();

        for (int i = 0; i < transactionNodes.getLength(); i++) {

            Element transactionElement =
                    (Element) transactionNodes.item(i);

            String paymentId = getChildText(
                    transactionElement,
                    "OrgnlEndToEndId"
            );

            String transactionStatus = getChildText(
                    transactionElement,
                    "TxSts"
            );

            String reasonCode = getNestedChildText(
                    transactionElement,
                    "StsRsnInf",
                    "Rsn",
                    "Cd"
            );

            String additionalInfo = getChildText(
                    transactionElement,
                    "AddtlInf"
            );

            if (paymentId == null || paymentId.isBlank()) {
                throw new IllegalArgumentException(
                        "PAIN.002 transaction is missing OrgnlEndToEndId"
                );
            }

            if (transactionStatus == null || transactionStatus.isBlank()) {
                throw new IllegalArgumentException(
                        "PAIN.002 transaction is missing TxSts for payment "
                                + paymentId
                );
            }

            transactionStatuses.add(
                    new TransactionStatus(
                            paymentId,
                            transactionStatus,
                            reasonCode,
                            additionalInfo
                    )
            );
        }

        return transactionStatuses;
    }

    private String getChildText(Element parent, String tagName) {

        NodeList nodes = parent.getChildNodes();

        for (int i = 0; i < nodes.getLength(); i++) {

            Node node = nodes.item(i);

            if (node instanceof Element element
                    && tagName.equals(element.getLocalName())) {

                String value = element.getTextContent();

                return value == null ? null : value.trim();
            }
        }

        return null;
    }

    private String getNestedChildText(
            Element parent,
            String... elementNames) {

        Element current = parent;

        for (String elementName : elementNames) {

            Element child = getChildElement(current, elementName);

            if (child == null) {
                return null;
            }

            current = child;
        }

        String value = current.getTextContent();

        return value == null ? null : value.trim();
    }

    private Element getChildElement(Element parent, String tagName) {

        NodeList nodes = parent.getChildNodes();

        for (int i = 0; i < nodes.getLength(); i++) {

            Node node = nodes.item(i);

            if (node instanceof Element element
                    && tagName.equals(element.getLocalName())) {

                return element;
            }
        }

        return null;
    }

}