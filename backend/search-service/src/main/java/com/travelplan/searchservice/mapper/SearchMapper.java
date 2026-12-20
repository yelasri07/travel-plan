package com.travelplan.searchservice.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.travelplan.searchservice.dto.EventDTO.TravelEvent;
import com.travelplan.searchservice.dto.SearchDTO.SearchTravel;
import com.travelplan.searchservice.dto.TravelDTO.ActivityOutput;
import com.travelplan.searchservice.dto.TravelDTO.DestinationOutput;
import com.travelplan.searchservice.dto.TravelDTO.TravelOutput;
import com.travelplan.searchservice.models.TravelDocument;
import com.travelplan.searchservice.models.TravelDocument.SuggestInput;

public final class SearchMapper {

    private static final int MAX_SUGGEST_INPUT_LENGTH = 100;

    private SearchMapper() {
    }

    // Kafka event -> Elasticsearch document
    public static TravelDocument fromEvent(TravelEvent event) {
        return buildDocument(
                event.id(),
                event.title(),
                event.description(),
                clean(event.countries()),
                clean(event.locations()),
                clean(event.activities()),
                clean(event.accommodation()),
                event.transportation_details(),
                event.price() == null ? 0.0 : event.price().doubleValue(),
                event.start_date(),
                event.end_date(),
                event.user_id(),
                clean(event.media_url()),
                event.created_at(),
                event.updated_at());
    }

    // travel-service TravelOutput (reindex) -> Elasticsearch document
    public static TravelDocument fromTravel(TravelOutput travel) {
        List<DestinationOutput> destinations = travel.destinations() == null ? List.of() : travel.destinations();
        List<ActivityOutput> activities = travel.activities() == null ? List.of() : travel.activities();

        List<String> countries = destinations.stream().map(DestinationOutput::country).toList();
        List<String> locations = destinations.stream().map(DestinationOutput::location).toList();
        List<String> accommodation = destinations.stream().map(DestinationOutput::accommodation).toList();
        List<String> activityTitles = activities.stream().map(ActivityOutput::title).toList();

        return buildDocument(
                travel.id(),
                travel.title(),
                travel.description(),
                clean(countries),
                clean(locations),
                clean(activityTitles),
                clean(accommodation),
                travel.transportation_details(),
                travel.price() == null ? 0.0 : travel.price().doubleValue(),
                travel.start_date(),
                travel.end_date(),
                travel.user_id(),
                clean(travel.media_url()),
                travel.created_at(),
                travel.updated_at());
    }

    // Elasticsearch document -> response returned to the frontend
    public static SearchTravel toSearchTravel(TravelDocument doc, Instant now) {
        Instant startDate = parseInstant(doc.start_date());

        return new SearchTravel(
                doc.id(),
                doc.title(),
                doc.description(),
                startDate,
                parseInstant(doc.end_date()),
                doc.transportation_details(),
                BigDecimal.valueOf(doc.price()).setScale(2, RoundingMode.HALF_UP),
                List.of(),
                List.of(),
                doc.manager_id(),
                parseInstant(doc.created_at()),
                parseInstant(doc.updated_at()),
                nullToEmpty(doc.media_url()),
                statusOf(startDate, now),
                nullToEmpty(doc.countries()),
                nullToEmpty(doc.locations()));
    }

    private static TravelDocument buildDocument(
            String id, String title, String description,
            List<String> countries, List<String> locations, List<String> activities,
            List<String> accommodation, String transportationDetails,
            double price, Instant startDate, Instant endDate, String managerId,
            List<String> mediaUrl, Instant createdAt, Instant updatedAt) {

        return new TravelDocument(
                id,
                title,
                description,
                countries,
                locations,
                activities,
                accommodation,
                transportationDetails,
                price,
                toIso(startDate),
                toIso(endDate),
                managerId,
                statusOf(startDate, Instant.now()),
                mediaUrl,
                toIso(createdAt),
                toIso(updatedAt),
                suggestions(title, locations, countries, activities));
    }

    // completion field values: trip title, locations, countries and activities
    static List<SuggestInput> suggestions(String title, List<String> locations, List<String> countries,
            List<String> activities) {
        List<SuggestInput> result = new ArrayList<>();
        addSuggestion(result, title == null ? List.of() : List.of(title), 10);
        addSuggestion(result, locations, 5);
        addSuggestion(result, countries, 5);
        addSuggestion(result, activities, 2);
        return result;
    }

    private static void addSuggestion(List<SuggestInput> result, List<String> values, int weight) {
        List<String> inputs = clean(values).stream()
                .map(value -> value.length() > MAX_SUGGEST_INPUT_LENGTH
                        ? value.substring(0, MAX_SUGGEST_INPUT_LENGTH)
                        : value)
                .toList();

        if (!inputs.isEmpty()) {
            result.add(new SuggestInput(inputs, weight));
        }
    }

    static List<String> clean(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
    }

    static String statusOf(Instant startDate, Instant now) {
        return startDate != null && !startDate.isAfter(now) ? "COMPLETED" : "UPCOMING";
    }

    static String toIso(Instant instant) {
        return instant == null ? null : instant.toString();
    }

    static Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static List<String> nullToEmpty(List<String> values) {
        return values == null ? List.of() : values;
    }

}
