package com.sarab.flightagent.scheduler;

import com.sarab.flightagent.model.FlightWatch;
import com.sarab.flightagent.model.PriceObservation;
import com.sarab.flightagent.notification.NotificationService;
import com.sarab.flightagent.repository.FlightWatchRepository;
import com.sarab.flightagent.repository.PriceObservationRepository;
import com.sarab.flightagent.service.FlightPriceAgentService;
import com.sarab.flightagent.tool.FlightQuote;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class PriceCheckScheduler {

    private static final Logger log = LoggerFactory.getLogger(PriceCheckScheduler.class);

    private final FlightWatchRepository watchRepo;
    private final PriceObservationRepository observationRepo;
    private final FlightPriceAgentService agentService;
    private final NotificationService notificationService;

    public PriceCheckScheduler(FlightWatchRepository watchRepo,
                                PriceObservationRepository observationRepo,
                                FlightPriceAgentService agentService,
                                NotificationService notificationService) {
        this.watchRepo = watchRepo;
        this.observationRepo = observationRepo;
        this.agentService = agentService;
        this.notificationService = notificationService;
    }

    // Default cadence: every 6 hours. Per-watch overrides (watch.getCheckCron()) are left as
    // a hook for a future dynamic-scheduling registrar (TaskScheduler + ScheduledFuture per watch)
    // rather than baked in here, since Spring's @Scheduled cron is static at startup.
    @Scheduled(cron = "${flightagent.check-cron:0 0 */6 * * *}")
    public void checkAllActiveWatches() {
        var watches = watchRepo.findByActiveTrue();
        log.info("Running price check for {} active watch(es)", watches.size());

        for (FlightWatch watch : watches) {
            try {
                checkWatch(watch);
            } catch (Exception e) {
                // one bad tool call / parse failure should never kill the whole batch
                log.error("Price check failed for watch {}: {}", watch.getId(), e.getMessage(), e);
            }
        }
    }

    private void checkWatch(FlightWatch watch) {
        FlightQuote quote = agentService.findCheapestFor(watch);
        watch.setLastCheckedAt(Instant.now());

        if (!quote.found()) {
            watchRepo.save(watch);
            return;
        }

        PriceObservation observation = new PriceObservation();
        observation.setWatchId(watch.getId());
        observation.setPrice(quote.price());
        observation.setAirline(quote.airline());
        observation.setRawSummary(quote.summary());
        observationRepo.save(observation);

        boolean isNewLow = watch.getBestPriceSeen() == null
                || quote.price().compareTo(watch.getBestPriceSeen()) < 0;
        boolean underTarget = watch.getTargetPrice() != null
                && quote.price().compareTo(watch.getTargetPrice()) <= 0;

        if (isNewLow) {
            watch.setBestPriceSeen(quote.price());
            watch.setBestPriceAirline(quote.airline());
        }
        watchRepo.save(watch);

        // Notify on a genuine new low, or whenever it's at/under the user's target price.
        if (isNewLow || underTarget) {
            notificationService.notifyPriceDrop(watch, quote);
        }
    }
}
