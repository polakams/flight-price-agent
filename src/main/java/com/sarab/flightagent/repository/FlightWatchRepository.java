package com.sarab.flightagent.repository;

import com.sarab.flightagent.model.FlightWatch;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface FlightWatchRepository extends MongoRepository<FlightWatch, String> {
    List<FlightWatch> findByActiveTrue();
}
