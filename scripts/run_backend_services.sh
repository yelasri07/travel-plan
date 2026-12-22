#!/bin/bash

set -e

SERVICES=(
    "api-gateway"
    "media-service"
    "travel-service"
    "user-service"
    "payment-service"
    "booking-service"
    "feedback-service"
    "report-service"
    "recommendation-service"
    "search-service"
)

# If arguments are provided, run only those services.
# Otherwise, run all services.
if [ "$#" -gt 0 ]; then
    SERVICES=("$@")
fi

mkdir -p logs

for SERVICE in "${SERVICES[@]}"; do
    if [ -d "backend/$SERVICE" ]; then
        (
            cd "backend/$SERVICE"
            chmod +x mvnw
            echo "Starting $SERVICE..."
            ./mvnw spring-boot:run > "../../logs/${SERVICE}.log" 2>&1
        ) &
    else
        echo "Warning: Service '$SERVICE' not found at backend/$SERVICE"
    fi
done

echo "All services are starting..."
wait
