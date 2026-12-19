# Search Service

Elasticsearch-based travel search and autocomplete.

## How it works

- `travel-service` stays the source of truth (PostgreSQL).
- On create/update, `travel-service` publishes the travel to the Kafka topic `recommendation-travel-events` (keyed by travel id).
- On delete, it publishes the travel id to `recommendation-travel-deletion-events` (keyed by travel id).
- `search-service` (port `8089`, consumer group `searchGroup`) reads both topics and keeps the Elasticsearch index `travels` in sync (idempotent upsert/delete by travel id).
- `recommendation-service` reads the same travel topic and ignores the extra fields added for search.
- If Elasticsearch is down, search endpoints answer `503 Service Unavailable` and the frontend shows a friendly fallback message instead of an error.

## Elasticsearch index

Index `travels` is created automatically on startup (or on the first operation if Elasticsearch was down at startup).

| Field | Type | Notes |
| --- | --- | --- |
| `id` | keyword | document id is the travel id |
| `title` | search_as_you_type | boosted in text search |
| `description` | text | |
| `countries` | text + `keyword` subfield | free text search and exact country filter |
| `locations` | search_as_you_type | |
| `activities`, `accommodation`, `transportation_details` | text | |
| `price` | double | range filter |
| `start_date`, `end_date`, `created_at`, `updated_at` | date | ISO-8601 strings |
| `manager_id`, `status`, `media_url` | keyword | |
| `suggest` | completion | title (weight 10), locations/countries (5), activities (2) |

## Endpoints

All endpoints are behind the API gateway at `/api/search/**` and require a JWT with `TRAVEL_READ`.

### `GET /search`

Query parameters:

| Parameter | Description |
| --- | --- |
| `q` | free text search (fuzzy, best fields; title/locations boosted). Blank/absent lists all travels |
| `country` | exact country match |
| `minPrice`, `maxPrice` | price range |
| `startDate`, `endDate` | `yyyy-MM-dd`, filter on `start_date` (UTC day bounds) |
| `page` | default `0` |
| `size` | default `8`, max `50` |

Results are sorted by score (when `q` is given) and then by `start_date` ascending.
The response has the same shape as Spring's `Page<Travel>` and each travel has the same fields as `travel-service` `TravelOutput` plus `countries` and `locations`, so the frontend can reuse the travel card.

### `GET /search/autocomplete`

Query parameters: `q` (prefix), `limit` (default `8`, max `20`).
Returns a JSON array of unique suggestions from the `suggest` completion field (fuzzy, duplicates skipped).

### `POST /search/reindex`

Admin only (`TRAVEL_DELETE` authority). Rebuilds the index from `travel-service` through Feign (`GET /travels?page&size`, then `GET /travels/{id}` for each travel) and returns `{ "indexed": n, "pages": p }`. Useful after an outage or when Elasticsearch data is lost. Returns `503` if `travel-service` or Elasticsearch is unavailable.

## Configuration

Environment variables:

| Variable | Default | Description |
| --- | --- | --- |
| `ELASTICSEARCH_URL` | `http://localhost:9200` | Elasticsearch URL |
| `KAFKA_URL` | `localhost:29092` | Kafka bootstrap servers |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | Eureka server |

## Running locally

```bash
# 1. create the docker networks (once)
./scripts/create_docker_networks.sh

# 2. start the infrastructure (Elasticsearch, Kafka, databases, ...)
docker compose -f docker-compose.infra.yaml up -d

# 3. start the service
cd backend/search-service
./mvnw spring-boot:run
```

Check that the index exists:

```bash
curl http://localhost:9200/_cat/indices/travels?v
```

## Frontend

- `/search` page: autocomplete combobox (debounced 250ms, keyboard navigation, ARIA attributes), filters (country, price range, date range), results with `app-travel-card`, pagination, loading/empty/error states.
- Autocomplete failures are ignored (no suggestions are shown), search failures show a "Search is not available right now" message with a retry button.

## Tests

```bash
cd backend/search-service && ./mvnw test
cd frontend && npm test -- --watch=false
```
