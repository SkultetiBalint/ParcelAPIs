# Parcel Handler – Gateway Service

Ez az alkalmazás egy **gateway / proxy réteg**, amely a Data Service
végpontjait teszi elérhetővé egy külön porton.

Az alkalmazás:
- nem tartalmaz adatbázist
- nem tartalmaz üzleti logikát
- továbbítja a kéréseket az 1. alkalmazás felé
- továbbadja az Authorization headert (JWT)

---

## Funkcionalitás

- Ügyfelek lekérdezése
- Csomagok lekérdezése
- Csomagok feladó szerint
- Csomagok címzett szerint
- Csomag eseménytörténet lekérdezése
- Token továbbítása a backend felé

---

## Használt technológiák

- Java 17
- Spring Boot 3.0.5
- Spring Web
- RestTemplate
- Maven
- Docker

---

## Projekt beállítások

### Port: 8082


### Backend URL
```properties
data.service.base-url=http://localhost:8081
```

## Alkalmazás buildelése

```bash
mvn clean package
```
---

## Alkalmazás futtatása

### Maven

```bash
mvn spring-boot:run
```

### JAR file

```bash
java -jar target/*.jar
```

### Docker

```bash
docker build -t parcel-gateway-service .
docker run -p 8081:8081 parcel-gateway-service
```
---

## REST végpontok

### Clients
- GET /service-api/clients

### Parcels
- GET /service-api/parcels


### Clientekhez tartozó csomagok
- GET /service-api/clients/{email}/sent-parcels
- GET /service-api/clients/{email}/received-parcels

### Csomag eseménytörténet
- GET /service-api/parcels/{parcelId}}/trackings
