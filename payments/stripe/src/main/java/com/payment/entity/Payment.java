package com.payment.entity;

import com.payment.dto.PaymentRequest;
import com.payment.enums.PaymentMethod;
import com.payment.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
@Entity
@Table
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

    public static Payment buildPayment(PaymentRequest request,PaymentMethod paymentMethod){
        return Payment.builder()
                .bookingId(request.BookingId())
                .amount(request.amount())
                .paymentDate(LocalDate.now())
                .paymentMethod(paymentMethod)
                .paymentStatus(PaymentStatus.PENDING)
                .build();
    }

}
