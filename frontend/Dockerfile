# Stage 1: Build the frontend static assets
FROM node:22.23.3-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

# Stage 2: Serve the assets using Nginx
FROM nginx:1.25-alpine

# Copy custom Nginx configuration
COPY nginx.conf /etc/nginx/nginx.conf

# Copy static files from build stage to Nginx html directory
COPY --chown=nginx:nginx --from=build /app/dist/frontend/browser /usr/share/nginx/html
COPY --chown=nginx:nginx certs/server.crt /etc/nginx
COPY --chown=nginx:nginx certs/server.key /etc/nginx

USER nginx

# Start Nginx directly with custom config
ENTRYPOINT ["nginx", "-c", "/etc/nginx/nginx.conf"]
CMD ["-g", "daemon off;"]