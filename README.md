# Travel Plan

A travel platform with three roles: **travelers** book trips, **travel managers** organize them, and **admins** oversee everything.

It is made of small Spring Boot services behind one API gateway, with an Angular frontend.

## What each role can do

| Role | Main actions |
| --- | --- |
| Traveler | Search travels, get recommendations, book and pay, cancel until 3 days before departure, give feedback after the trip, report users or travels, see personal statistics |
| Travel manager | All traveler actions, plus: create and edit travels, manage subscribers, see income and feedback, withdraw earnings |
| Admin | All the actions above, plus: manage users and travels, see the managers ranking, all the feedback, income reports, and review reports |

## Architecture

```
Browser -> frontend (nginx, HTTPS) -> api-gateway (checks the JWT) -> services
```

| Service | Port | Role | Data |
| --- | --- | --- | --- |
| `api-gateway` | 8080 | Single entry point, checks the JWT | Redis |
| `discovery-service` | 8761 | Eureka: the services find each other here | - |
| `user-service` | 8085 | Accounts, login, roles | PostgreSQL, Redis |
| `travel-service` | 8084 | Travels, destinations, activities | PostgreSQL, Redis |
| `media-service` | 8082 | Images of the travels | PostgreSQL, Cloudinary |
| `booking-service` | 8086 | Bookings and subscribers | PostgreSQL, Redis |
| `payment-service` | 8083 | PayPal payments, refunds, payouts | PostgreSQL, Redis |
| `feedback-service` | 8087 | Ratings and comments | PostgreSQL |
| `report-service` | 8090 | Reports against users or travels | PostgreSQL |
| `search-service` | 8089 | Search and autocomplete | Elasticsearch |
| `recommendation-service` | 8088 | Personal recommendations | Neo4j |

### How the data stays consistent

- PostgreSQL is the source of truth. Each service that uses it has its own database.
- When something changes, the service sends a **Kafka** message and the other services update their own data. For example, a new travel is sent to Elasticsearch and Neo4j.
- When a service needs an answer immediately, it calls the other service with **Feign**.

### Search and recommendations

- **Elasticsearch** gives fast search with autocomplete and accepts typing mistakes. More details in [docs/search-service.md](docs/search-service.md).
- **Neo4j** links users to the travels they booked and rated. It recommends upcoming travels with the same **country**, **price range** or **duration**.

### If a service fails

- Docker restarts a service that crashes (`restart: always`).
- The other services keep working. For example, if Elasticsearch is down, the search page shows a message, but users can still list and read the travels.

## Run the project

You need Docker with Docker Compose. The commands start from the root of the project.

1. Create the `.env` file and fill in your own values:

   ```bash
   cp .env.example .env
   ```

   | Variable | Use |
   | --- | --- |
   | `DB_USER`, `DB_PASSWORD` | PostgreSQL |
   | `JWT_SECRET` | Signs the login tokens |
   | `INTERNAL_AUTH_SECRET` | Protects the calls between services |
   | `ADMIN_EMAIL`, `ADMIN_PASSWORD` | First admin account (username: `admin`) |
   | `NEO4J_DB_USERNAME`, `NEO4J_DB_PASSWORD` | Neo4j |
   | `CLOUDINARY_URL` | Image storage |
   | `PAYPAL_CLIENT_ID`, `PAYPAL_CLIENT_SECRET` | PayPal sandbox |

2. Create the frontend settings:

   ```bash
   cd frontend/src/app/core/environments
   cp environment.example.ts environment.ts
   cd -
   ```

   Set `url` to `https://localhost:8080`, and `paypal_client_id` to your PayPal client id.

3. Create the certificate and the Docker networks (only the first time):

   ```bash
   bash scripts/generate_cert.sh
   bash scripts/create_docker_networks.sh
   ```

4. Start the databases, then the application:

   ```bash
   docker compose -f docker-compose.infra.yaml up -d
   docker compose up -d --build
   ```

5. Wait about one minute, then open <https://localhost:8080>. The browser shows a warning because the certificate is self-signed.

To add demo users and travels: `python3 scripts/generate_demo_data.py`

## Tests

```bash
# backend: all the services, or only the ones you name
./scripts/build_and_test_backend_services.sh
./scripts/build_and_test_backend_services.sh user-service payment-service

# frontend
./scripts/build_and_test_frontend.sh

# end-to-end: the application must be running
python3 scripts/e2e_test.py

# load test: 50 users at the same time, every action must take less than 5 seconds
python3 scripts/load_test.py
```

The Jenkins pipeline builds and tests all the services, checks the code with SonarQube, deploys, then runs the end-to-end test. Setup guide: [docs/infrastructure/ci-cd-pipline.md](docs/infrastructure/ci-cd-pipline.md).

## Security and personal data

- Passwords are hashed with BCrypt, and the browser uses HTTPS.
- The API checks the role or the owner of the data.
- Card numbers never reach our servers: PayPal handles them.
- Users accept the privacy policy (`/privacy`) when they sign up.
- Users can delete their account. This is refused while they have an unfinished trip or money to withdraw. Payment records are kept for accounting.

## Folders

| Folder | Content |
| --- | --- |
| `backend/` | The Spring Boot services |
| `frontend/` | The Angular application |
| `scripts/` | Build, test, deploy and demo scripts |
| `ansible/` | Server setup (Docker, databases, Jenkins, monitoring) |
| `docs/` | More documentation |
