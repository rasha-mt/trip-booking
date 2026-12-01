package com.example.paypal.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AuthorizeOrderResponseDTO {
    private String id;
    private String status;

    @JsonProperty("purchase_units")
    private List<PurchaseUnitPaymentsDTO> purchaseUnits;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PurchaseUnitPaymentsDTO {
        private PaymentsDTO payments;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PaymentsDTO {
        private List<AuthorizationDTO> authorizations;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AuthorizationDTO {
        private String id;
        private String status;
        private MoneyDTO amount;

        @JsonProperty("expiration_time")
        private String expirationTime;
    }
}
