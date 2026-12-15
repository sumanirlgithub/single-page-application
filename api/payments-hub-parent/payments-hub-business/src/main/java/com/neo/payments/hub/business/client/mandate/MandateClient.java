package com.neo.payments.hub.business.client.mandate;

import com.neo.payments.hub.model.mandate.MandateResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * A useful design principle:
 * - Client class: Make the HTTP call and let exceptions propagate.
 * - Business service: Handle exceptions when business-specific decisions are required.
 * - Controller / global exception handler: Convert unhandled exceptions into appropriate API responses.
 */
@Component
public class MandateClient {

    private final RestClient restClient;

    public MandateClient(
            @Qualifier("mandateRestClient") RestClient restClient) {

        this.restClient = restClient;
    }

    public MandateResponse getBankAccount(String idUmr) {
        return restClient.get()
                .uri("/api/v1/mandates/{idUmr}", idUmr)
                .retrieve()
                .body(MandateResponse.class);
    }
}