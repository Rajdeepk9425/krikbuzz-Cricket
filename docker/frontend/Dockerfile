# syntax=docker/dockerfile:1
# ---- Build stage: compile the Vite/React app ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json* ./
RUN npm ci
COPY . .
RUN npm run build

# ---- Runtime stage: serve static files via nginx + reverse-proxy API/WS ----
FROM nginx:alpine AS runtime
# Custom nginx config: serves the SPA and proxies /api + /ws to the backend
COPY nginx.conf /etc/nginx/conf.d/default.conf
# Built static assets
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -qO- http://localhost/ || exit 1
CMD ["nginx", "-g", "daemon off;"]
