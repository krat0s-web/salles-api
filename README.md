# salles-api

API REST de **réservation de salles** (Java 21, Spring Boot, JPA). Le point délicat est de ne jamais accepter deux réservations qui se chevauchent sur la même salle, même quand les demandes arrivent en même temps.

## Fonctionnalités

| Méthode | Route | Rôle |
|---|---|---|
| `POST` | `/api/rooms` | Créer une salle (nom unique, capacité) |
| `GET` | `/api/rooms`, `/api/rooms/{id}` | Lister, consulter |
| `DELETE` | `/api/rooms/{id}` | Supprimer (`409` s'il reste des réservations à venir) |
| `POST` | `/api/rooms/{id}/bookings` | Réserver un créneau (`409` s'il est pris) |
| `GET` | `/api/rooms/{id}/bookings?date=2099-03-10` | Réservations actives d'un jour |
| `GET` | `/api/rooms/available?start=…&end=…&minCapacity=` | Salles libres sur un créneau |
| `DELETE` | `/api/bookings/{id}` | Annuler (annulation logique, l'historique reste) |

Documentation interactive : `/swagger-ui.html` (OpenAPI). Santé : `/actuator/health`.

## Choix de conception

- **Règle de chevauchement** : deux créneaux se chevauchent si `début_A < fin_B` et `fin_A > début_B`. Les bornes sont exclues, donc 10 h–11 h et 11 h–12 h sont compatibles.
- **Concurrence** : la réservation prend un verrou en écriture (`PESSIMISTIC_WRITE`) sur la ligne de la salle avant de vérifier le chevauchement. Sans lui, deux requêtes simultanées passeraient toutes les deux la vérification. Un test lance 10 threads sur le même créneau : exactement un réussit.
- **Validation** : Bean Validation sur les entrées, fin après début, 8 heures maximum, début dans le futur.
- **Erreurs** : réponses `application/problem+json` (RFC 9457), avec le détail par champ pour les erreurs de validation.
- **Séparation** : contrôleur, service (transactions, règles métier), repositories. Pas d'entité JPA exposée, des DTO à la place.
- **Profils** : H2 en mémoire par défaut avec trois salles de démo, PostgreSQL avec `SPRING_PROFILES_ACTIVE=prod`.

## Lancer

```bash
./mvnw spring-boot:run          # http://localhost:8080/swagger-ui.html
./mvnw verify                   # tests (8 tests d'intégration, dont la concurrence)
```

Exemple :

```bash
curl -X POST localhost:8080/api/rooms/1/bookings -H 'Content-Type: application/json' \
  -d '{"title":"Sprint review","organizer":"Youcef","start":"2099-03-10T10:00:00","end":"2099-03-10T11:00:00"}'
```

## Déploiement (Docker, ex. Render + PostgreSQL)

Le `Dockerfile` construit l'image en deux étapes. Variables d'environnement en production : `DB_URL` (`jdbc:postgresql://hôte:5432/base`), `DB_USER`, `DB_PASSWORD`.

## Pistes d'amélioration

Authentification (JWT, rôles), migrations Flyway à la place de `ddl-auto=update`, réservations récurrentes, fuseaux horaires.
