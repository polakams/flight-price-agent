package com.sarab.flightagent.service;

import com.sarab.flightagent.model.FlightWatch;
import com.sarab.flightagent.tool.FlightQuote;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
public class FlightPriceAgentService {

    private final ChatClient chatClient;
    private static final DateTimeFormatter D = DateTimeFormatter.ISO_LOCAL_DATE;

    public FlightPriceAgentService(ChatClient flightAgentChatClient) {
        this.chatClient = flightAgentChatClient;
    }

    public FlightQuote findCheapestFor(FlightWatch watch) {
        String tripDescription = watch.getReturnDate() != null
                ? "round trip, departing %s and returning %s".formatted(watch.getDepartDate().format(D), watch.getReturnDate().format(D))
                : "one-way, departing %s".formatted(watch.getDepartDate().format(D));

        String prompt = """
                Find the cheapest available %s flight from %s to %s, %s.
                Use the flight search tool(s) available to you - do not estimate from memory.
                If the tool supports a flexible date window, check +/- 1 day as well and report
                the single cheapest option overall. Include a booking URL if the tool returns one.
                """.formatted(
                        watch.getReturnDate() != null ? "round-trip" : "one-way",
                        watch.getOriginAirport(), watch.getDestinationAirport(), tripDescription);

        FlightQuote quote = chatClient.prompt()
                .user(prompt)
                .call()
                .entity(FlightQuote.class);

        return quote != null ? quote : FlightQuote.notFound();
    }
}
