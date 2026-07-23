package com.sarab.flightagent.notification;

import com.sarab.flightagent.model.FlightWatch;
import com.sarab.flightagent.tool.FlightQuote;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final JavaMailSender mailSender;

    public NotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Sends a "here's a cheaper fare, go book it yourself" email. Deliberately does NOT
     * include any action that purchases or reserves the ticket - the agent's job ends at
     * surfacing the option; buying is always a deliberate human step.
     */
    public void notifyPriceDrop(FlightWatch watch, FlightQuote quote) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(watch.getNotifyEmail());
        message.setSubject("Cheaper fare found: %s -> %s at %s %s"
                .formatted(watch.getOriginAirport(), watch.getDestinationAirport(), quote.currency(), quote.price()));
        message.setText("""
                Found a cheaper fare for your watched route.

                Route: %s -> %s
                Depart: %s%s
                Price: %s %s (%s, %d stop(s))
                Summary: %s

                Booking link: %s

                This is informational only - nothing has been booked or reserved.
                """.formatted(
                        watch.getOriginAirport(), watch.getDestinationAirport(),
                        watch.getDepartDate(),
                        watch.getReturnDate() != null ? " / Return: " + watch.getReturnDate() : "",
                        quote.currency(), quote.price(), quote.airline(), quote.stops(),
                        quote.summary(),
                        quote.bookingUrl() != null ? quote.bookingUrl() : "(none returned by search tool)"
                ));
        mailSender.send(message);
    }
}
