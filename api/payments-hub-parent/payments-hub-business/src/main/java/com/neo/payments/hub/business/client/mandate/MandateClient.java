package com.neo.payments.hub.business.client.mandate;

import com.neo.payments.hub.model.mandate.MandateResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * A useful design principle:
 * - Client class: Make the HTTP call and let exceptions propagate.
 * - Business service: Handle exceptions when business-specific decisions are required.
 * - Controller / global exception handler: Convert unhandled exceptions into appropriate API responses.
 */
@Component
@Slf4j
public class MandateClient {

    private final RestClient restClient;

    public MandateClient(
            @Qualifier("mandateRestClient") RestClient restClient) {

        this.restClient = restClient;
    }

    public MandateResponse getBankAccount(String idUmr) {
        log.info("event=DOWNSTREAM_REQUEST_STARTED downstreamService=mandate-service operation=getBankAccount");
        try {
            MandateResponse response = restClient.get()
                    .uri("/api/v1/mandates/{idUmr}", idUmr)
                    .header("X-Correlation-Id", MDC.get("correlationId"))
                    .retrieve()
                    .body(MandateResponse.class);

            log.info( "event=DOWNSTREAM_REQUEST_COMPLETED downstreamService=mandate-service operation=getBankAccount");
            return response;

        } catch (RestClientException exception) {
            log.error("event=DOWNSTREAM_REQUEST_FAILED downstreamService=mandate-service operation=getBankAccount", exception);
            throw exception;
        }
    }

}