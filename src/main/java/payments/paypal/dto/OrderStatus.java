package payments.paypal.dto;

public enum OrderStatus {
    CREATED,
    SAVED,
    APPROVED,
    AUTHORIZED,
    VOIDED,
    COMPLETED,
    PAYER_ACTION_REQUIRED;
}