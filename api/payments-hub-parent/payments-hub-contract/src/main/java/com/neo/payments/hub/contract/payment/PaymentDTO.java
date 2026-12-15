package com.neo.payments.hub.contract.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "paymentMethod",
        visible = true
)
@JsonSubTypes({
        @JsonSubTypes.Type(
                value = DirectDebitPaymentDTO.class,
                name = "DIRECT_DEBIT"
        ),
        @JsonSubTypes.Type(
                value = CardPaymentDTO.class,
                name = "CARD"
        )
})
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class PaymentDTO implements Serializable {

    private static final long serialVersionID = 1L;

    private String originatingSystemReference;

    private Integer idInternal;

    private String idEntity;

    private BigDecimal amountRemit;

    private PaymentAction paymentAction;

    private PaymentMethod paymentMethod;

    private PaymentSource paymentSource;

    private String currency;

    private LocalDate requestedCollectionDate;

    private LocalDate lodgmentDate;

    private LocalDate rejectedDate;

    private LocalDate creditedDate;

    private String idUser;


}