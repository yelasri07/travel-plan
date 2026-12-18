package com.travelplan.searchservice.services;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.travelplan.searchservice.dto.EventDTO.TravelEvent;
import com.travelplan.searchservice.dto.PageResponse;
import com.travelplan.searchservice.dto.SearchDTO.SearchTravel;
import com.travelplan.searchservice.dto.TravelDTO.TravelOutput;
import com.travelplan.searchservice.exception.SearchUnavailableException;
import com.travelplan.searchservice.mapper.SearchMapper;
import com.travelplan.searchservice.models.TravelDocument;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.ElasticsearchException;
import co.elastic.clients.elasticsearch._types.Refresh;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.CompletionSuggestOption;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.Suggestion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class SearchService {

    private static final int DEFAULT_PAGE_SIZE = 8;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int DEFAULT_AUTOCOMPLETE_LIMIT = 8;
    private static final int MAX_AUTOCOMPLETE_LIMIT = 20;
    private static final String SUGGEST_NAME = "travel-suggestions";

    // fields used by the free text search (^ = boost)
    private static final List<String> SEARCH_FIELDS = List.of(
            "title^3",
            "title._2gram^2",
            "title._3gram^2",
            "locations^2",
            "locations._2gram",
            "locations._3gram",
            "countries^2",
            "description",
            "activities",
            "accommodation",
            "transportation_details");

    private final ElasticsearchClient client;
    private final TravelIndexManager indexManager;

    public void indexTravel(TravelEvent event) {
        if (event == null || event.id() == null || event.id().isBlank()) {
            log.warn("Ignoring travel event without id");
            return;
        }
        indexDocument(SearchMapper.fromEvent(event));
    }

    // used by the reindex endpoint with the full travel from travel-service
    public void indexTravel(TravelOutput travel) {
        if (travel == null || travel.id() == null || travel.id().isBlank()) {
            log.warn("Ignoring travel without id");
            return;
        }
        indexDocument(SearchMapper.fromTravel(travel));
    }

    private void indexDocument(TravelDocument document) {
        indexManager.ensureIndexExists();
        try {
            // upsert by travel id, so repeated Kafka events are safe
            client.index(i -> i
                    .index(TravelIndexManager.INDEX)
                    .id(document.id())
                    .document(document)
                    .refresh(Refresh.WaitFor));
        } catch (IOException | ElasticsearchException e) {
            throw new SearchUnavailableException("Could not index travel " + document.id(), e);
        }
    }

    public void deleteTravel(String travelId) {
        if (travelId == null || travelId.isBlank()) {
            return;
        }
        indexManager.ensureIndexExists();
        try {
            client.delete(d -> d
                    .index(TravelIndexManager.INDEX)
                    .id(travelId)
                    .refresh(Refresh.WaitFor));
        } catch (ElasticsearchException e) {
            // already deleted (or index missing) is not an error
            if (e.status() != 404) {
                throw new SearchUnavailableException("Could not delete travel " + travelId, e);
            }
        } catch (IOException e) {
            throw new SearchUnavailableException("Could not delete travel " + travelId, e);
        }
    }

    public PageResponse<SearchTravel> search(String query, String country, BigDecimal minPrice, BigDecimal maxPrice,
            Instant startDate, Instant endDate, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size <= 0 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);

        indexManager.ensureIndexExists();
        SearchRequest request = buildSearchRequest(query, country, minPrice, maxPrice, startDate, endDate,
                safePage, safeSize);

        try {
            SearchResponse<TravelDocument> response = client.search(request, TravelDocument.class);
            Instant now = Instant.now();
            List<SearchTravel> content = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(Objects::nonNull)
                    .map(document -> SearchMapper.toSearchTravel(document, now))
                    .toList();

            long total = response.hits().total() == null ? content.size() : response.hits().total().value();
            return PageResponse.of(content, safePage, safeSize, total);
        } catch (IOException | ElasticsearchException e) {
            throw new SearchUnavailableException("Search is temporarily unavailable", e);
        }
    }

    private SearchRequest buildSearchRequest(String query, String country, BigDecimal minPrice, BigDecimal maxPrice,
            Instant startDate, Instant endDate, int page, int size) {

        BoolQuery.Builder bool = new BoolQuery.Builder();
        boolean hasQuery = query != null && !query.isBlank();

        if (hasQuery) {
            String trimmedQuery = query.trim();
            bool.must(m -> m.multiMatch(mm -> mm
                    .query(trimmedQuery)
                    .fields(SEARCH_FIELDS)
                    .type(TextQueryType.BestFields)
                    .fuzziness("AUTO")));
        } else {
            // no text: list travels, still applying the filters below
            bool.must(m -> m.matchAll(ma -> ma));
        }

        if (country != null && !country.isBlank()) {
            bool.filter(f -> f.term(t -> t
                    .field("countries.keyword")
                    .value(country.trim())));
        }

        if (minPrice != null || maxPrice != null) {
            bool.filter(f -> f.range(r -> r.number(n -> {
                n.field("price");
                if (minPrice != null) {
                    n.gte(minPrice.doubleValue());
                }
                if (maxPrice != null) {
                    n.lte(maxPrice.doubleValue());
                }
                return n;
            })));
        }

        if (startDate != null || endDate != null) {
            bool.filter(f -> f.range(r -> r.date(d -> {
                d.field("start_date");
                if (startDate != null) {
                    d.gte(startDate.toString());
                }
                if (endDate != null) {
                    d.lte(endDate.toString());
                }
                return d;
            })));
        }

        Query finalQuery = Query.of(q -> q.bool(bool.build()));
        SearchRequest.Builder request = new SearchRequest.Builder()
                .index(TravelIndexManager.INDEX)
                .from(page * size)
                .size(size)
                .trackTotalHits(t -> t.enabled(true))
                .query(finalQuery);

        // best matches first when searching, then closest start date
        if (hasQuery) {
            request.sort(s -> s.score(sc -> sc.order(SortOrder.Desc)));
        }
        request.sort(s -> s.field(fs -> fs
                .field("start_date")
                .order(SortOrder.Asc)));

        return request.build();
    }

    public List<String> autocomplete(String prefix, int limit) {
        if (prefix == null || prefix.isBlank()) {
            return List.of();
        }
        int safeLimit = limit <= 0 ? DEFAULT_AUTOCOMPLETE_LIMIT : Math.min(limit, MAX_AUTOCOMPLETE_LIMIT);

        indexManager.ensureIndexExists();
        try {
            SearchResponse<TravelDocument> response = client.search(s -> s
                    .index(TravelIndexManager.INDEX)
                    .size(0)
                    .suggest(suggest -> suggest
                            .suggesters(SUGGEST_NAME, fs -> fs
                                    .prefix(prefix.trim())
                                    .completion(c -> c
                                            .field("suggest")
                                            .size(safeLimit)
                                            .skipDuplicates(true)
                                            .fuzzy(f -> f.fuzziness("AUTO"))))),
                    TravelDocument.class);

            return extractSuggestions(response, safeLimit);
        } catch (IOException | ElasticsearchException e) {
            throw new SearchUnavailableException("Autocomplete is temporarily unavailable", e);
        }
    }

    private List<String> extractSuggestions(SearchResponse<TravelDocument> response, int limit) {
        Map<String, List<Suggestion<TravelDocument>>> suggest = response.suggest();
        if (suggest == null) {
            return List.of();
        }

        return suggest.getOrDefault(SUGGEST_NAME, List.of()).stream()
                .filter(Suggestion::isCompletion)
                .flatMap(suggestion -> suggestion.completion().options().stream())
                .map(CompletionSuggestOption::text)
                .filter(Objects::nonNull)
                .distinct()
                .limit(limit)
                .toList();
    }

}
