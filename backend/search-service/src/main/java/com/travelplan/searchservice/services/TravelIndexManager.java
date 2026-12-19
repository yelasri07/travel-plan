package com.travelplan.searchservice.services;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Component;

import com.travelplan.searchservice.exception.SearchUnavailableException;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.mapping.TypeMapping;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// creates the "travels" index with its mapping the first time it is needed
@Component
@RequiredArgsConstructor
@Slf4j
public class TravelIndexManager {

    public static final String INDEX = "travels";

    private final ElasticsearchClient client;
    private final AtomicBoolean ready = new AtomicBoolean(false);

    public void ensureIndexExists() {
        if (ready.get()) {
            return;
        }

        synchronized (this) {
            if (ready.get()) {
                return;
            }

            try {
                boolean exists = client.indices().exists(e -> e.index(INDEX)).value();
                if (!exists) {
                    createIndex();
                    log.info("Created Elasticsearch index '{}'", INDEX);
                }
                ready.set(true);
            } catch (IOException | ElasticsearchException e) {
                throw new SearchUnavailableException("Search index is not available", e);
            }
        }
    }

    private void createIndex() throws IOException {
        client.indices().create(c -> c
                .index(INDEX)
                .settings(s -> s
                        .numberOfShards("1")
                        .numberOfReplicas("0"))
                .mappings(travelMapping()));
    }

    // search_as_you_type for title/locations (partial words), completion field for autocomplete,
    // text + keyword for countries (free text search and exact country filter)
    static TypeMapping travelMapping() {
        return TypeMapping.of(m -> m
                .properties("id", p -> p.keyword(k -> k))
                .properties("title", p -> p.searchAsYouType(s -> s))
                .properties("description", p -> p.text(t -> t))
                .properties("countries", p -> p.text(t -> t
                        .fields("keyword", f -> f.keyword(k -> k))))
                .properties("locations", p -> p.searchAsYouType(s -> s))
                .properties("activities", p -> p.text(t -> t))
                .properties("accommodation", p -> p.text(t -> t))
                .properties("transportation_details", p -> p.text(t -> t))
                .properties("price", p -> p.double_(d -> d))
                .properties("start_date", p -> p.date(d -> d))
                .properties("end_date", p -> p.date(d -> d))
                .properties("manager_id", p -> p.keyword(k -> k))
                .properties("status", p -> p.keyword(k -> k))
                .properties("media_url", p -> p.keyword(k -> k))
                .properties("created_at", p -> p.date(d -> d))
                .properties("updated_at", p -> p.date(d -> d))
                .properties("suggest", p -> p.completion(c -> c
                        .maxInputLength(100))));
    }

}
