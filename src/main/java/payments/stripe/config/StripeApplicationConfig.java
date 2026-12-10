package payments.stripe.config;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StripeApplicationConfig {
    @Value("${stripe.secret.key}")
    private String stripeSecretKey ;

    @PostConstruct
    public void print(){
        Stripe.apiKey = stripeSecretKey;
    }



}
