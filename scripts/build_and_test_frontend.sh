
#!/bin/bash

# Stop the script if any command fails
set -e

cd frontend

# Install dependencies
echo ""
echo ">>> Installing dependencies..."
npm ci

# Build for production
echo ""
echo ">>> Building frontend for production..."
npm run build

# Run tests
echo ""
echo ">>> Running frontend tests..."
npm run test -- --watch=false

echo ""
echo "========================================"
echo " Frontend build and tests completed!"
echo "========================================"
