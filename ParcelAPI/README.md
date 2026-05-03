# Parcel Handler - Data Service

Ez a backend alkalmazas PostgreSQL adatbazist hasznal.

## Futtatas

Az alkalmazas inditasa elott a PostgreSQL-nek futnia kell.

Alapertelmezett kapcsolat:

- host: `localhost`
- port: `5432`
- database: `parcelapi`
- username: `parcel_user`
- password: `parcel_password`

## Adatbazis inditasa Dockerrel

A projekt gyokereben levo compose fajl elindit egy PostgreSQL kontenert:

```bash
docker compose up -d postgres-db
```

Ezutan indithatod a Spring Boot appot.

Ha az alkalmazast is Dockerrel akarod futtatni:

```bash
docker compose up --build
```

## Fontos

- Az alkalmazas mar nem hasznal H2-t.
- A projekt mar nem tolt be automatikus tesztadatokat.
- A tablakat indulaskor a `schema.sql` hozza letre.

## Swagger

`http://localhost:8081/swagger-ui/index.html#/`
