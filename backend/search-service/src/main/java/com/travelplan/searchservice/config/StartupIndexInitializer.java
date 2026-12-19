package com.travelplan.searchservice.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.travelplan.searchservice.services.TravelIndexManager;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// creates the index at startup when Elasticsearch is up.
// if Elasticsearch is down, the service still starts and search endpoints answer 503.
@Component
@RequiredArgsConstructor
@Slf4j
public class StartupIndexInitializer implements ApplicationRunner {

    private final TravelIndexManager indexManager;

    @Override
    public void run(ApplicationArguments args) {
        try {
            indexManager.ensureIndexExists();
            log.info("Elasticsearch index '{}' is ready", TravelIndexManager.INDEX);
        } catch (RuntimeException e) {
            log.warn("Could not prepare Elasticsearch index at startup: {}", e.getMessage());
        }
    }
}
