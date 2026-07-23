package com.sarab.flightagent.repository;

import com.sarab.flightagent.model.PriceObservation;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface PriceObservationRepository extends MongoRepository<PriceObservation, String> {
    List<PriceObservation> findByWatchIdOrderByObservedAtDesc(String watchId);
}
