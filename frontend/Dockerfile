# Stage 1: Build the frontend static assets
FROM node:22.23.3-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
ARG API_URL=""
ARG PAYPAL_CLIENT_ID=""
RUN printf "export const environment = {\n    url: '%s',\n    paypal_client_id: '%s'\n};\n" \
    "${API_URL}" "${PAYPAL_CLIENT_ID}" > src/app/core/environments/environment.ts
RUN npm run build

# Stage 2: Serve the assets using Nginx
FROM nginx:1.25-alpine

# Copy custom Nginx configuration
COPY nginx.conf /etc/nginx/nginx.conf

# Copy static files from build stage to Nginx html directory
COPY --chown=nginx:nginx --from=build /app/dist/frontend/browser /usr/share/nginx/html

# Use the provided certificates when present, otherwise generate a self-signed dev certificate
COPY certs /tmp/certs
RUN if [ -f /tmp/certs/server.crt ] && [ -f /tmp/certs/server.key ]; then \
        cp /tmp/certs/server.crt /tmp/certs/server.key /etc/nginx/; \
    else \
        apk add --no-cache --virtual .cert-deps openssl; \
        openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
            -keyout /etc/nginx/server.key \
            -out /etc/nginx/server.crt \
            -subj "/CN=localhost" \
            -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"; \
        apk del .cert-deps; \
    fi \
    && chown nginx:nginx /etc/nginx/server.crt /etc/nginx/server.key \
    && chmod 600 /etc/nginx/server.key \
    && rm -rf /tmp/certs

USER nginx

# Start Nginx directly with custom config
ENTRYPOINT ["nginx", "-c", "/etc/nginx/nginx.conf"]
CMD ["-g", "daemon off;"]
