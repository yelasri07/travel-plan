package com.travelplan.recommendationservice.models;

import java.util.List;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// a travel saved in Neo4j, with the fields needed to show a travel card
// the links to Country, PriceRange and DurationRange are created with Cypher in TravelNodeRepository
@Node("Travel")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TravelNode {

    // same id as in travel-service
    @Id
    private String id;

    private String title;

    private String description;

    private double price;

    // dates are saved as milliseconds, so Cypher can compare them with timestamp()
    private long startDate;

    private long endDate;

    // the travel manager who created the travel
    private String managerId;

    private List<String> mediaUrl;

}
