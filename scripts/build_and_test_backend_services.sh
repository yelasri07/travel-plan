#!/bin/bash

# Stop the script if any command fails
set -e

SERVICES=(
    "api-gateway"
    "media-service"
    "payment-service"
    "travel-service"
    "user-service"
    "booking-service"
    "feedback-service"
    "report-service"
    "recommendation-service"
    "search-service"
)

if [ "$#" -eq 0 ]; then
    # No arguments → use all services
    SELECTED_SERVICES=("${SERVICES[@]}")
else
    # Arguments provided → use only those services
    SELECTED_SERVICES=("$@")
fi

for service in "${SELECTED_SERVICES[@]}"; do
    (
        cd "backend/$service"
        ./mvnw clean package
    )
done