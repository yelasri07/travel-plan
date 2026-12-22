#!/bin/bash

# Creates the environment.ts file of the frontend (Git ignores this file, so Jenkins does not have it).
# How to use: ./scripts/create_frontend_environment.sh <path of the .env file>

# Stop the script if any command fails
set -e

FILE="frontend/src/app/core/environments/environment.ts"

if [ -f "$FILE" ]; then
    echo "environment.ts already exists, nothing to do."
    exit 0
fi

# Read the PayPal client id from the .env file (without quotes)
# The client id is public, only the client secret must stay hidden
CLIENT_ID=$(grep "^PAYPAL_CLIENT_ID=" "$1" | cut -d "=" -f 2- | tr -d "\"'\r")

if [ -z "$CLIENT_ID" ]; then
    echo "PAYPAL_CLIENT_ID is missing in the .env file."
    exit 1
fi

# The url is empty: the browser calls /api on the same address as the website
cat > "$FILE" <<EOF
export const environment = {
    url: '',
    paypal_client_id: '$CLIENT_ID'
}
EOF

echo "environment.ts created."
