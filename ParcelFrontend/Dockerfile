# syntax=docker/dockerfile:1

# ---- Build ---------------------------------------------------------------
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# ---- Kiszolgálás: Caddy (statikus fájlok + /gateway-api továbbítás) ----------
FROM caddy:2-alpine
COPY Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist/parcel-frontend/browser /srv
ENV SITE_ADDRESS=:80 \
    GATEWAY_UPSTREAM=gateway:8082
EXPOSE 80 443
HEALTHCHECK --interval=15s --timeout=3s --retries=5 CMD wget -qO- http://127.0.0.1:2019/config/ > /dev/null || exit 1
