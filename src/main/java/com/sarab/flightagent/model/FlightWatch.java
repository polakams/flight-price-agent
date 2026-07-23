package com.sarab.flightagent.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Document(collection = "flight_watches")
public class FlightWatch {

    @Id
    private String id;

    private String originAirport;      // e.g. "PHL"
    private String destinationAirport; // e.g. "HYD"
    private LocalDate departDate;
    private LocalDate returnDate;       // nullable for one-way

    /** Notify only when a price at or below this is found. Null = notify on any drop vs. baseline. */
    private BigDecimal targetPrice;

    private BigDecimal bestPriceSeen;
    private String bestPriceAirline;
    private Instant lastCheckedAt;

    private String notifyEmail;
    private boolean active = true;

    // cron-like cadence for this specific watch, e.g. "0 0 */6 * * *" (every 6h). Falls back to global default.
    private String checkCron;

    // -- getters/setters --
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getOriginAirport() { return originAirport; }
    public void setOriginAirport(String originAirport) { this.originAirport = originAirport; }
    public String getDestinationAirport() { return destinationAirport; }
    public void setDestinationAirport(String destinationAirport) { this.destinationAirport = destinationAirport; }
    public LocalDate getDepartDate() { return departDate; }
    public void setDepartDate(LocalDate departDate) { this.departDate = departDate; }
    public LocalDate getReturnDate() { return returnDate; }
    public void setReturnDate(LocalDate returnDate) { this.returnDate = returnDate; }
    public BigDecimal getTargetPrice() { return targetPrice; }
    public void setTargetPrice(BigDecimal targetPrice) { this.targetPrice = targetPrice; }
    public BigDecimal getBestPriceSeen() { return bestPriceSeen; }
    public void setBestPriceSeen(BigDecimal bestPriceSeen) { this.bestPriceSeen = bestPriceSeen; }
    public String getBestPriceAirline() { return bestPriceAirline; }
    public void setBestPriceAirline(String bestPriceAirline) { this.bestPriceAirline = bestPriceAirline; }
    public Instant getLastCheckedAt() { return lastCheckedAt; }
    public void setLastCheckedAt(Instant lastCheckedAt) { this.lastCheckedAt = lastCheckedAt; }
    public String getNotifyEmail() { return notifyEmail; }
    public void setNotifyEmail(String notifyEmail) { this.notifyEmail = notifyEmail; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getCheckCron() { return checkCron; }
    public void setCheckCron(String checkCron) { this.checkCron = checkCron; }
}
