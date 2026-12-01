package com.example.paypal.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CaptureResponseDTO {
    private String id;
    private String status;
    private MoneyDTO amount;

    @JsonProperty("final_capture")
    private Boolean finalCapture;
}
