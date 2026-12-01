package com.example.paypal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PurchaseUnit {
    @JsonProperty("reference_id")
    private String referenceId;

    private String description;

    @JsonProperty("custom_id")
    private String customId;

    private MoneyDTO amount;
}