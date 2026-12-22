# Peer Tutoring Exchange

Spring Boot Lab 02: a REST API for tutor profiles and the tutoring offers they own.

Java 17, Spring Boot 4.1.2, Spring Data JPA, PostgreSQL, Maven wrapper.

## Setup

You need Java 17 and a running PostgreSQL server.

Create the database:

```bash
createdb peer_tutoring_exchange
```

Start the app:

```bash
./mvnw spring-boot:run
```

The API runs at `http://localhost:8080`. Hibernate creates the tables on the first start.

### Database settings

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/peer_tutoring_exchange` |
| `DB_USERNAME` | your computer's login name |
| `DB_PASSWORD` | empty |

The defaults suit a Homebrew PostgreSQL install. If yours has a `postgres` user with a password:

```bash
DB_USERNAME=postgres DB_PASSWORD=your_password ./mvnw spring-boot:run
```

## Endpoints

| Method | Path | Purpose | Success |
|---|---|---|---|
| POST | `/api/profiles` | Create a profile | 201 |
| GET | `/api/profiles` | List profiles | 200 |
| GET | `/api/profiles/{id}` | Get one profile | 200 |
| PUT | `/api/profiles/{id}` | Replace a profile | 200 |
| PATCH | `/api/profiles/{id}` | Change some fields | 200 |
| GET | `/api/profiles/search?tag=java` | Find profiles by tag | 200 |
| POST | `/api/listings` | Create a listing | 201 |
| GET | `/api/listings` | List listings | 200 |
| GET | `/api/listings/{id}` | Get one listing | 200 |
| PUT | `/api/listings/{id}` | Replace a listing | 200 |
| PATCH | `/api/listings/{id}` | Change some fields | 200 |
| GET | `/api/listings/search?tag=collections` | Find listings by tag | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | List one tutor's listings | 200 |

Search matches a complete tag and ignores case. Lists and searches with no matches return `[]`.

| Error | When |
|---|---|
| 400 | Invalid or missing input, blank search tag, malformed JSON |
| 404 | The record or the owner does not exist |
| 409 | Another tutor already uses the email |

### Examples

Create a profile:

```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}'
```

```json
{"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}
```

Create a listing (use the profile's `id` as `ownerId`):

```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}'
```

```json
{"id":1,"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}
```

Search, then find the listing through its owner:

```bash
curl "http://localhost:8080/api/profiles/search?tag=JaVa"
curl "http://localhost:8080/api/listings/search?tag=COLLections"
curl http://localhost:8080/api/listings/by-owner/1
```

Change one field:

```bash
curl -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Asha R"}'
```

PUT uses the same body as POST.

## DTO decisions

- Each entity has four records: `CreateRequest`, `ReplaceRequest`, `PatchRequest` and `Response`. Controllers never accept or return entities.
- Requests have no `id`. The database generates it and it never changes.
- Offers take and return `ownerId` instead of the whole tutor.
- Create and Replace require every field. Patch fields are optional, but supplied values must be valid.
- Bio and description allow 2000 characters. Name, email, title and each tag allow 255, which matches their columns.
- Text and tags are trimmed. Emails are stored in lowercase, so the unique column also blocks the same email in a different case.
- Validation runs before trimming, so an email sent with spaces around it is rejected with 400.

## PATCH and null

A field that is missing and a field that is `null` both mean "not supplied", so the old value stays. PATCH cannot clear a field, because every field is required. Blank text and an empty tag list return 400.

## Verification results

Tested on 22 December 2026 with Java 17.0.16 and PostgreSQL 16, using curl on a new database.

| Check | Observed |
|---|---|
| Asha Rao sample: create both, search both, look up by owner | 201, then 200 with the expected records |
| All 13 endpoints | 201 for POST, 200 for the rest |
| Search `JaVa` and `COLLections` | Found the `java` and `collections` records |
| Tutor tagged both `Java` and `java` | Returned once |
| Search with no match, and with part of a tag (`jav`) | 200 and `[]` |
| PATCH only the name | Email, bio and tags unchanged |
| PATCH with explicit `null` | Those fields unchanged |
| PUT and PATCH with the tutor's own email | 200 |
| Invalid input (missing, blank, too long, bad email, empty tags, malformed JSON) | 400 |
| Missing profile, listing or owner | 404 |
| Duplicate email on POST, PUT and PATCH, including different case | 409, record unchanged |
| 20 creates at the same moment with one new email | One 201, nineteen 409 |
| By owner: tutor with listings, tutor without, unknown tutor | 200 with the listing, 200 with `[]`, 404 |
| Stop and restart the app | Profiles and listings identical |
| Postman collection, run repeatedly | 51 requests and 99 assertions, 0 failures each time |

Known limit: text containing a NUL character (`\u0000`) returns 500, because PostgreSQL cannot store it.

## Postman

Import `postman_collection.json` and run the whole collection in order. It covers every endpoint and error case, and creates new emails on each run.
