package payments.paypal.dto;

public enum TransactionType {
    AUTHORIZATION,
    CAPTURE,
    VOID,
    REFUND;
}
