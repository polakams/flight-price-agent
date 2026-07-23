package com.sarab.flightagent.controller;

import com.sarab.flightagent.model.FlightWatch;
import com.sarab.flightagent.repository.FlightWatchRepository;
import com.sarab.flightagent.repository.PriceObservationRepository;
import com.sarab.flightagent.service.FlightPriceAgentService;
import com.sarab.flightagent.tool.FlightQuote;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/watches")
public class FlightWatchController {

    private final FlightWatchRepository watchRepo;
    private final PriceObservationRepository observationRepo;
    private final FlightPriceAgentService agentService;

    public FlightWatchController(FlightWatchRepository watchRepo,
                                  PriceObservationRepository observationRepo,
                                  FlightPriceAgentService agentService) {
        this.watchRepo = watchRepo;
        this.observationRepo = observationRepo;
        this.agentService = agentService;
    }

    @GetMapping
    public List<FlightWatch> list() {
        return watchRepo.findAll();
    }

    @PostMapping
    public FlightWatch create(@Valid @RequestBody FlightWatch watch) {
        return watchRepo.save(watch);
    }

    @GetMapping("/{id}/history")
    public Object history(@PathVariable String id) {
        return observationRepo.findByWatchIdOrderByObservedAtDesc(id);
    }

    /** Manual "check now" - useful for testing before you trust the scheduled job. */
    @PostMapping("/{id}/check-now")
    public FlightQuote checkNow(@PathVariable String id) {
        FlightWatch watch = watchRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No watch with id " + id));
        return agentService.findCheapestFor(watch);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        watchRepo.deleteById(id);
    }
}
