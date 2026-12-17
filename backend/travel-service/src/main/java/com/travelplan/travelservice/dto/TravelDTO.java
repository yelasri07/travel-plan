package com.travelplan.travelservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.travelplan.travelservice.models.enums.TravelStatus;
import com.travelplan.travelservice.validators.ValidTravelDates;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;

public class TravelDTO {
    
    @ValidTravelDates
    public record TravelInput(
        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must not exceed 150 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @NotNull(message = "Start date is required")
        @Future(message = "Start date must be in the future")
        Instant start_date,

        @NotNull(message = "End date is required")
        @Future(message = "End date must be in the future")
        Instant end_date,

        @Size(max = 1000, message = "Transportation details must not exceed 1000 characters")
        String transportation_details,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.00", message = "Price cannot be negative")
        @Digits(integer = 8, fraction = 2)
        BigDecimal price,

        @NotEmpty(message = "At least one destination is required") 
        @Size(max = 10, message = "Cannot exceed 10 destinations per travel plan")
        @Valid List<DestinationInput> 
        destinations, 

        @Size(max = 30, message = "Cannot exceed 30 activities per travel plan")
        @Valid List<ActivityInput>
        activities,

        @Size(max = 6, message = "Cannot exceed 6 media per travel plan")
        List<String> media_ids
    ) {
        public TravelInput {
            title = title == null ? "" : title.trim();
            description = description == null ? "" : description.trim();
            transportation_details = transportation_details == null ? "" : transportation_details.trim();
            media_ids = media_ids == null ? new ArrayList<>() : media_ids;
        }
    }

    public record DestinationInput(
        @NotBlank(message = "Location is required") 
        @Size(max = 50, message = "Location must not exceed 50 characters") 
        String location,

        @NotBlank(message = "Country is required")
        String country,

        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @Size(max = 30, message = "Accommodation must not exceed 30 characters")
        String accommodation
    ) {
        public DestinationInput {
            location = location == null ? "" : location.trim();
            country = country == null ? "" : country.trim();
            description = description == null ? "" : description.trim();
            accommodation = accommodation == null ? "" : accommodation.trim();
        }
    }

    public record ActivityInput(
        @NotBlank(message = "Activity title is required") 
        @Size(max = 150, message = "Activity title must not exceed 150 characters") 
        String title,

        @Size(max = 2000, message = "Description must not exceed 2000 characters") 
        String description
    ) {
        public ActivityInput {
            title = title == null ? "" : title.trim();
            description = description == null ? "" : description.trim();
        }
    }

    @Builder 
    public record TravelOutput(
        String id,
        String title,
        String description,
        Instant start_date,
        Instant end_date,
        String transportation_details,
        BigDecimal price,
        List<DestinationOutput> destinations,
        List<ActivityOutput> activities,
        String user_id,
        Instant created_at,
        Instant updated_at,
        List<String> media_url,
        TravelStatus status
    ) {}

    @Builder 
    public record DestinationOutput(
        String id,
        String location,
        String country,
        String description,
        String accommodation
    ) {}

    @Builder 
    public record ActivityOutput(
        String id,
        String title,
        String description
    ) {}

}
