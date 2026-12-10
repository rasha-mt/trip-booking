package payments.stripe.entity;


import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import lombok.*;
import org.springframework.data.annotation.Id;
import payments.stripe.dto.PaymentRequest;
import payments.stripe.enums.PaymentMethod;
import payments.stripe.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter

public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;
    private Long bookingId;
    private BigDecimal amount;
    LocalDate paymentDate;
    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;
    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;

    public static Payment buildPayment(PaymentRequest request, PaymentMethod paymentMethod){
        return Payment.builder()
                .bookingId(request.BookingId())
                .amount(request.amount())
                .paymentDate(LocalDate.now())
                .paymentMethod(paymentMethod)
                .paymentStatus(PaymentStatus.PENDING)
                .build();
    }

}
