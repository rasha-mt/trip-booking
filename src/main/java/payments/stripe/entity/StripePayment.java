package payments.stripe.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.Id;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
@Entity
@Table
public class StripePayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String sessionId;
    @OneToOne
    @JoinColumn
    private Payment paymentId ;



    public static StripePayment buildStripePayment(String sessionId,Payment payment){
        return StripePayment.builder()
                .sessionId(sessionId)
                .paymentId(payment)
                .build();
    }
}
