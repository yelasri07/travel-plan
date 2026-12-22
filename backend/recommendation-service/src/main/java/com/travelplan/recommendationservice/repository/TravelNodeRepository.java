package com.travelplan.recommendationservice.repository;

import java.util.List;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import com.travelplan.recommendationservice.models.TravelNode;

public interface TravelNodeRepository extends Neo4jRepository<TravelNode, String> {

    // 1. create the travel (or update it if it exists)
    // 2. remove its old links to country, price range and duration range
    // 3. create the new links
    @Query("""
            MERGE (t:Travel {id: $id})
            SET t.title = $title,
                t.description = $description,
                t.price = $price,
                t.startDate = $startDate,
                t.endDate = $endDate,
                t.managerId = $managerId,
                t.mediaUrl = $mediaUrl
            WITH t
            OPTIONAL MATCH (t)-[old:GOES_TO|HAS_PRICE|HAS_DURATION]->()
            DELETE old
            WITH DISTINCT t
            MERGE (p:PriceRange {name: $priceRange})
            MERGE (t)-[:HAS_PRICE]->(p)
            MERGE (d:DurationRange {name: $durationRange})
            MERGE (t)-[:HAS_DURATION]->(d)
            WITH t
            UNWIND $countries AS countryName
            MERGE (c:Country {name: countryName})
            MERGE (t)-[:GOES_TO]->(c)
            """)
    void saveTravel(
            @Param("id") String id,
            @Param("title") String title,
            @Param("description") String description,
            @Param("price") double price,
            @Param("startDate") long startDate,
            @Param("endDate") long endDate,
            @Param("managerId") String managerId,
            @Param("mediaUrl") List<String> mediaUrl,
            @Param("priceRange") String priceRange,
            @Param("durationRange") String durationRange,
            @Param("countries") List<String> countries);

    // removes the travel and all its links
    @Query("MATCH (t:Travel {id: $id}) DETACH DELETE t")
    void deleteTravel(@Param("id") String id);

    @Query("MERGE (:User {id: $userId})")
    void saveUser(@Param("userId") String userId);

    // removes the user with their bookings and ratings
    @Query("MATCH (u:User {id: $userId}) DETACH DELETE u")
    void deleteUser(@Param("userId") String userId);

    @Query("""
            MERGE (u:User {id: $userId})
            MERGE (t:Travel {id: $travelId})
            MERGE (u)-[:BOOKED]->(t)
            """)
    void saveBooking(@Param("userId") String userId, @Param("travelId") String travelId);

    @Query("MATCH (:User {id: $userId})-[b:BOOKED]->(:Travel {id: $travelId}) DELETE b")
    void deleteBooking(@Param("userId") String userId, @Param("travelId") String travelId);

    // a user has only one rating per travel, so we update it if it exists
    @Query("""
            MERGE (u:User {id: $userId})
            MERGE (t:Travel {id: $travelId})
            MERGE (u)-[r:RATED]->(t)
            SET r.rating = $rating
            """)
    void saveRating(@Param("userId") String userId, @Param("travelId") String travelId, @Param("rating") int rating);

    // personal recommendations:
    // 1. take the travels the user booked (skip the ones rated 1 or 2 stars, no rating counts as 3)
    // 2. find upcoming travels with the same country, price range or duration range
    // 3. each shared feature adds the rating as points, the best score comes first
    @Query("""
            MATCH (u:User {id: $userId})-[:BOOKED]->(past:Travel)
            OPTIONAL MATCH (u)-[r:RATED]->(past)
            WITH u, past, coalesce(r.rating, 3) AS rating
            WHERE rating >= 3
            MATCH (past)-[:GOES_TO|HAS_PRICE|HAS_DURATION]->(feature)<-[:GOES_TO|HAS_PRICE|HAS_DURATION]-(rec:Travel)
            WHERE rec.startDate > $minStartDate
              AND rec.managerId <> $userId
              AND NOT (u)-[:BOOKED]->(rec)
            WITH rec, sum(rating) AS score
            ORDER BY score DESC
            LIMIT $limit
            RETURN rec
            """)
    List<TravelNode> findRecommendedTravels(
            @Param("userId") String userId,
            @Param("minStartDate") long minStartDate,
            @Param("limit") int limit);

    // fallback for new users (no bookings yet):
    // the most booked upcoming travels, then the ones whose manager has the best average rating
    @Query("""
            MATCH (t:Travel)
            WHERE t.startDate > $minStartDate
              AND t.managerId <> $userId
              AND NOT EXISTS { MATCH (:User {id: $userId})-[:BOOKED]->(t) }
            OPTIONAL MATCH (t)<-[b:BOOKED]-(:User)
            WITH t, count(b) AS bookings
            OPTIONAL MATCH (:User)-[r:RATED]->(:Travel {managerId: t.managerId})
            WITH t, bookings, coalesce(avg(r.rating), 0) AS managerRating
            ORDER BY bookings DESC, managerRating DESC
            LIMIT $limit
            RETURN t
            """)
    List<TravelNode> findPopularTravels(
            @Param("userId") String userId,
            @Param("minStartDate") long minStartDate,
            @Param("limit") int limit);

}
