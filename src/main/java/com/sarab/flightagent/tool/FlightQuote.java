package com.sarab.flightagent.tool;

import java.math.BigDecimal;

/**
 * Structured extraction target for ChatClient's .entity(FlightQuote.class) call.
 * Spring AI converts this to a JSON-schema instruction under the hood and parses
 * the model's tool-augmented answer back into this record.
 */
public record FlightQuote(
        boolean found,
        BigDecimal price,
        String currency,
        String airline,
        int stops,
        String departTime,
        String arrivalTime,
        String bookingUrl,
        String summary
) {
    public static FlightQuote notFound() {
        return new FlightQuote(false, null, null, null, 0, null, null, null, "No matching itinerary found");
    }
}
