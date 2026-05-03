package com.showsphere.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * NotificationService
 *
 * In production: integrate with SendGrid / AWS SES / Twilio.
 * Currently logs the notification details.
 */
@Service
@Slf4j
public class NotificationService {

    public void sendBookingConfirmation(String email, String bookingRef,
                                        String showTitle, LocalDateTime showTime) {
        // TODO: Replace with actual email provider SDK call
        log.info("📧 Sending confirmation to {} | Booking: {} | Show: {} at {}",
                email, bookingRef, showTitle, showTime);

        // Simulate email sending latency
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        log.info("✅ Confirmation sent to {}", email);
    }

    public void sendBookingCancellation(String email, String bookingRef) {
        log.info("📧 Sending cancellation to {} | Booking: {}", email, bookingRef);
    }
}
