# Parcel Handler - Gateway Service

Ez az alkalmazas egy gateway/proxy reteg, amely a backend vegpontjait
teszi elerhetove kulon porton.

Az alkalmazas:
- nem tartalmaz adatbazist
- nem tartalmaz uzleti logikat
- tovabbitja a kereseket a ParcelAPI fele
- tovabbadja az auth kerest a backendnek

## Hasznalt technologiak

- Java 17
- Spring Boot 3.0.5
- Spring Web
- Spring Security
- OpenFeign
- Maven
- Docker

## Beallitasok

- port: `8082`
- backend base URL: `http://localhost:8081`

## Futtatas

```bash
mvn spring-boot:run
```

vagy

```bash
java -jar target/*.jar
```

## Docker

```bash
docker build -t parcel-gateway-service .
docker run -p 8082:8082 parcel-gateway-service
```

## REST vegpontok

- `GET /gateway-api/clients`
- `GET /gateway-api/parcels`
- `GET /gateway-api/clients/{email}/sent-parcels`
- `GET /gateway-api/clients/{email}/received-parcels`
- `GET /gateway-api/parcels/{parcelId}/trackings`
- `POST /gateway-api/auth/login`
