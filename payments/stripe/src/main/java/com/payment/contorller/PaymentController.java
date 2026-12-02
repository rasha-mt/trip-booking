package com.payment.contorller;


import com.payment.dto.PaymentRequest;
import com.payment.dto.PaymentResponse;
import com.payment.enums.PaymentMethod;
import com.payment.payment.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/payment")
public class PaymentController {

    private final PaymentService paymentService;


    @PostMapping("/checkout")
    public ResponseEntity<PaymentResponse> initiatePayment(@RequestParam PaymentMethod paymentMethod, @RequestBody PaymentRequest request) {
        PaymentResponse response = paymentService.pay(request,paymentMethod);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }



    @GetMapping("/success")
    public String onPaymentSuccess(){
        return "Payment Status: Successful\n" +
                "Thank you for your payment! We have successfully processed your transaction.";
    }
    @GetMapping("/failure")
    public String onPaymentFailure(){
        return "Payment Status: Declined / Unsuccessful\n"+
                "Your payment could not be processed.";
    }
}