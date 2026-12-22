# Home Repair Service Hub — Lab 02

Spring Boot REST API for managing customer profiles (`CustomerProfile`) and repair request listings (`RepairRequest`) backed by PostgreSQL and Spring Data JPA.

- **Application name:** `Home Repair Service Hub`
- **Base package:** `edu.sst.homerepairservicehub`
- **Entry point:** `edu.sst.homerepairservicehub.HomeRepairServiceHubApplication`
- **Stack:** Java 21 target, Spring Boot `4.1.3`, Maven, Spring Data JPA, Jakarta Bean Validation, PostgreSQL

## Project Structure

```text
src/main/java/edu/sst/homerepairservicehub/
├── HomeRepairServiceHubApplication.java
├── controller/
│   ├── CustomerProfileController.java   # /api/profiles
│   └── RepairRequestController.java     # /api/listings
├── service/
│   ├── CustomerProfileService.java
│   └── RepairRequestService.java
├── repository/
│   ├── CustomerProfileRepository.java
│   └── RepairRequestRepository.java
├── entity/
│   ├── CustomerProfile.java
│   └── RepairRequest.java
└── dto/
    ├── CustomerProfileCreateRequest.java
    ├── CustomerProfileReplaceRequest.java
    ├── CustomerProfilePatchRequest.java
    ├── CustomerProfileResponse.java
    ├── RepairRequestCreateRequest.java
    ├── RepairRequestReplaceRequest.java
    ├── RepairRequestPatchRequest.java
    └── RepairRequestResponse.java
```

Out of scope for Lab 02 (intentionally excluded): authentication, pagination, global error handler (`@RestControllerAdvice`), provider accounts, quotes, bookings, private addresses, and job tracking.

## Prerequisites & Database Setup

- JDK 21+ (compiled and verified with JDK `25.0.5.1` targeting `--release 21`)
- Maven 3.9+ (or cached wrapper distribution)
- PostgreSQL running locally with a database named `homerepairservicehub`

Create the PostgreSQL database:

```sql
CREATE DATABASE homerepairservicehub;
```

Default connection settings in `src/main/resources/application.properties` (overridable via environment variables):

| Environment Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/homerepairservicehub` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |

`spring.jpa.hibernate.ddl-auto=update` creates/updates the schema (`customer_profiles`, `customer_profile_tags`, `repair_requests`, `repair_request_tags`) and preserves records across application restarts.

## Run & Test Commands

Run automated integration tests (uses in-memory H2 in PostgreSQL compatibility mode from `src/test/resources/application.properties`):

```powershell
mvn clean test
```

Package and run against PostgreSQL:

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/homerepairservicehub"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your-password"
mvn spring-boot:run
```

## API Endpoints

### Customer Profiles (`/api/profiles`)

| Method | Path | Controller Method | Success | Notes |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201 Created` | Validates input; rejects duplicate email (`409`, case-insensitive) |
| `GET` | `/api/profiles` | `findAll` | `200 OK` | Returns `[]` when empty |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` | Returns `404` if missing, `400` if `id <= 0` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` | Full editable state replacement; preserves `id` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` | Partial update; omitted or `null` fields remain unchanged |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `200 OK` | Complete case-insensitive tag match, distinct records |

### Repair Requests (`/api/listings`)

| Method | Path | Controller Method | Success | Notes |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201 Created` | Checks `customerId` exists (`404` if missing) |
| `GET` | `/api/listings` | `findAll` | `200 OK` | Returns `[]` when empty |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` | Returns `404` if missing, `400` if `id <= 0` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` | Full editable state replacement; verifies owner exists |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` | Partial update; omitted or `null` fields remain unchanged |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `200 OK` | Complete case-insensitive tag match, distinct records |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` | Checks owner exists (`404` if missing); returns `[]` if no listings |

### Repository Methods

- `CustomerProfileRepository`: `findByEmailIgnoreCase(String email)` and `findDistinctByTag(@Param("tag") String tag)` (custom JPQL with `LOWER(t) = LOWER(:tag)`).
- `RepairRequestRepository`: `findDistinctByTag(@Param("tag") String tag)` (custom JPQL with `LOWER(t) = LOWER(:tag)`) and `findByOwner_Id(Long ownerId)`.

## Sample Walkthrough (curl)

1. Create **Sam Patel**:

```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Sam Patel",
    "email": "sam@example.test",
    "description": "Customer in North District",
    "tags": ["north-district"]
  }'
```

2. Create **Leaking kitchen tap** under Sam Patel (`customerId: 1`):

```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Leaking kitchen tap",
    "description": "Kitchen tap leaks at the base",
    "tags": ["plumbing"],
    "customerId": 1
  }'
```

3. Search by tag (case-insensitive) and retrieve via owner:

```bash
curl "http://localhost:8080/api/profiles/search?tag=NoRtH-DiStRiCt"
curl "http://localhost:8080/api/listings/search?tag=PLUMBING"
curl "http://localhost:8080/api/listings/by-owner/1"
```

## DTO & Update Design Decisions

- **Java `record` DTOs:** All 8 request/response DTOs are immutable records in `edu.sst.homerepairservicehub.dto`. Entities stay strictly inside the persistence and service layers; `RepairRequestResponse` exposes `customerId` instead of embedding the `CustomerProfile` entity.
- **PUT vs PATCH:**
  - `PUT` requires the full editable state (`name`, `email`, `description`, `tags` for profiles; `title`, `description`, `tags`, `customerId` for listings). Missing/blank required fields return `400 Bad Request`. If `tags` is omitted or `null` on `PUT`, tags are replaced with an empty list.
  - `PATCH` updates only supplied fields and preserves generated IDs and omitted fields.
- **Explicit `null` handling in `PATCH`:** Both omitted fields and explicit `null` values leave the stored value unchanged. Non-null blank strings (e.g., `"   "`) or lists containing blank/`null` tag entries return `400 Bad Request`. Passing an explicit empty array (`"tags": []`) clears existing tags.
- **Tag normalization:** Valid tags are trimmed and deduplicated case-insensitively (preserving first-seen casing) before persisting in `@ElementCollection` join tables.
- **Email uniqueness:** Checked case-insensitively via `findByEmailIgnoreCase` on create, replace, and patch (updating a profile with its own email succeeds, including case changes). A `DataIntegrityViolationException` fallback also maps to `409 Conflict`.
- **Error handling:** Uses Spring Boot's default error controller with `ResponseStatusException` (`400`/`404`/`409`) and `server.error.include-message=always` — no global error handler is added.

## Postman Collection

Import [`postman/Home_Repair_Service_Hub_Lab02.postman_collection.json`](postman/Home_Repair_Service_Hub_Lab02.postman_collection.json) into Postman. It covers all endpoints, the Sam Patel walkthrough, mixed-case tag search, empty searches, `PUT`/`PATCH` explicit `null`, and `400`/`404`/`409` error checks.

## Verification Results

Executed offline via cached Maven `3.10.1` + JDK `25.0.5.1` (`--release 21`):

- `HomeRepairServiceHubIntegrationTest`: **6 tests run, 0 failures, 0 errors, 0 skipped** (`BUILD SUCCESS`, total time `36.351 s`):
  - `walkthroughCreateSearchAndOwnerLookup` — `201`/`200`, mixed-case tag searches, `by-owner` lookup, DTO field shape (`owner` absent)
  - `profilePutAndPatchPreserveIdAndHandleExplicitNull` — `PUT` replaces state & keeps ID, `PATCH` ignores explicit `null`, `tags: []` clears tags
  - `listingPutAndPatchPreserveUnchangedFields` — tag deduplication, `PATCH` preserves untouched fields and `customerId`
  - `duplicateEmailReturnsConflictCaseInsensitively` — `409 Conflict` on `POST` and `PATCH`
  - `emptyResultsAndNotFoundCases` — `[]` on unmatched searches and empty owner, `404` on missing records and unknown owners
  - `invalidInputsReturnBadRequest` — `400 Bad Request` on blank fields, bad email, blank tags, blank search tag, and non-positive `customerId`

> Note: Restart persistence against PostgreSQL should be verified once a local PostgreSQL server is running (create `homerepairservicehub`, run `mvn spring-boot:run`, create a record, restart the app, and confirm `GET /api/profiles` / `GET /api/listings` still return it).
