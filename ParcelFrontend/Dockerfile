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
# Nem root felhasználó (Trivy DS-0002). A 80/443-as portot nem root folyamat is megnyithatja:
# a Docker a konténerekben ezt alapból engedi (net.ipv4.ip_unprivileged_port_start=0), és a
# caddy bináris cap_net_bind_service képességgel érkezik. A /data (tanúsítványok) és a /config
# írható marad; az újonnan létrehozott Docker-kötetek ezt a tulajdonost öröklik.
RUN addgroup -S app && adduser -S -G app -H -s /sbin/nologin app \
 && mkdir -p /data/caddy /config/caddy \
 && chown -R app:app /data /config
COPY Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist/parcel-frontend/browser /srv
ENV SITE_ADDRESS=:80 \
    GATEWAY_UPSTREAM=gateway:8082
EXPOSE 80 443
HEALTHCHECK --interval=15s --timeout=3s --retries=5 CMD wget -qO- http://127.0.0.1:2019/config/ > /dev/null || exit 1
USER app
