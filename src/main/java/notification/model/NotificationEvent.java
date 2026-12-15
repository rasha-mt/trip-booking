
package com.mentorship.notification_service.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationEvent implements Notification {

    @NotBlank
    private String transactionId;

    @NotBlank
    private String userId;

    @NotBlank
    private String flightId;
}
