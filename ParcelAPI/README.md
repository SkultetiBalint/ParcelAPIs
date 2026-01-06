# Parcel Handler – Data Service

Ez az alkalmazás a rendszer **kiszolgáló (backend) oldala**, amely az üzleti adatokat
kezeli és REST API-n keresztül elérhetővé teszi.

Az alkalmazás:
- ügyfeleket
- csomagokat
- csomagkövetési eseményeket
- eseménytörténetet

kezel egy **H2 in-memory adatbázisban**.

---

## Funkcionalitás

- Ügyfelek kezelése
- Csomagok kezelése
- Csomagok feladó és címzett szerint
- Csomagok eseménytörténetének lekérdezése (rendezhető)
- JWT token alapú autentikáció
- Alapadatok betöltése induláskor
- H2 Console elérhető

---

## Használt technológiák

- Java 17
- Spring Boot 3.0.5
- Spring Web
- Spring Data JPA
- Spring Security (JWT)
- H2 in-memory database
- Liquibase
- MapStruct
- Lombok
- Maven
- Docker

---

## Projekt beállítások

### Port: 8081

### Adatbázis: H2 in-memory


### Adatbázis inicializálás
- `schema.sql` – táblák létrehozása
- `data.sql` – alapadatok beszúrása
- Liquibase changelog használatával

---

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
docker build -t parcel-data-service .
docker run -p 8081:8081 parcel-data-service
```
---

## REST végpontok

### Clients
- GET /api/clients/all
- GET /api/clients/{id}
- GET /api/clients/inactive-last-month
- GET /api/clients/top-senders

### Parcels
- GET /api/parcels/all
- GET /api/parcels/{id}
- GET /api/parcels/sender/{email}
- GET /api/parcels/receiver/{email}
- POST /api/parcels
- PUT /api/parcels
- DELETE /api/parcels/{id}

### Trackings
- GET /api/trackings/all
- GET /api/trackings/{id}
- GET /api/trackings/parcel/{parcelId}?sort=asc|desc
- POST /api/trackings
- PUT /api/trackings/{id}
- DELETE /api/trackings/{id}

---

## H2 Console elérése
http://localhost:8081/h2-console

---

## Bejelentkezési adatok
- JDBC URL: jdbc:h2:mem:dataservice
- Username: sa
- Password:

---

## Swagger elérése
http://localhost:8081/swagger-ui/index.html#/