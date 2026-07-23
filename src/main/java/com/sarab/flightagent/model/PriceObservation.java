package com.sarab.flightagent.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;

@Document(collection = "price_observations")
public class PriceObservation {

    @Id
    private String id;

    private String watchId;
    private BigDecimal price;
    private String airline;
    private String rawSummary; // short model-generated summary of the itinerary
    private Instant observedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getWatchId() { return watchId; }
    public void setWatchId(String watchId) { this.watchId = watchId; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getAirline() { return airline; }
    public void setAirline(String airline) { this.airline = airline; }
    public String getRawSummary() { return rawSummary; }
    public void setRawSummary(String rawSummary) { this.rawSummary = rawSummary; }
    public Instant getObservedAt() { return observedAt; }
    public void setObservedAt(Instant observedAt) { this.observedAt = observedAt; }
}
