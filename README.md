# Peer Tutoring Exchange

Spring Boot Lab 03: a REST API for tutor profiles and the tutoring offers they own, with validated requests, paginated collections and one consistent error format.

Java 17, Spring Boot 4.1.2, Spring Data JPA, Jakarta Bean Validation, PostgreSQL, Maven wrapper.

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

The API runs at `http://localhost:8080`. Hibernate creates the tables on the first start. A database from Lab 02 works without changes.

Run the automated tests (no database needed):

```bash
./mvnw test
```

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
| GET | `/api/profiles` | List profiles (paged) | 200 |
| GET | `/api/profiles/{id}` | Get one profile | 200 |
| PUT | `/api/profiles/{id}` | Replace a profile | 200 |
| PATCH | `/api/profiles/{id}` | Change some fields | 200 |
| GET | `/api/profiles/search?tag=java` | Find profiles by tag (paged) | 200 |
| POST | `/api/listings` | Create a listing | 201 |
| GET | `/api/listings` | List listings (paged) | 200 |
| GET | `/api/listings/{id}` | Get one listing | 200 |
| PUT | `/api/listings/{id}` | Replace a listing | 200 |
| PATCH | `/api/listings/{id}` | Change some fields | 200 |
| GET | `/api/listings/search?tag=collections` | Find listings by tag (paged) | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | List one tutor's listings (paged) | 200 |

Search matches a complete tag and ignores case.

## Pagination

The five paged routes accept `page` (default 0, minimum 0) and `size` (default 10, from 1 to 100). Results are sorted by ID.

```bash
curl "http://localhost:8080/api/profiles/search?tag=java&page=0&size=2"
```

```json
{
  "content": [{"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}],
  "page": 0,
  "size": 2,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

A page past the end returns 200 with empty `content` and the correct totals. With no matches, `totalPages` is 0 and `first` and `last` are both true.

## Validation

Text and tags are trimmed first, then checked.

| Data | Rule |
|---|---|
| Profile `name`, listing `title` | Required, 2 to 100 characters |
| `email` | Required, valid format, at most 254 characters, unique ignoring case |
| Profile `bio`, listing `description` | Required, 5 to 1000 characters |
| `tags` | Required array of 0 to 10 tags, each 1 to 40 characters |
| `ownerId` | Required, positive whole number |
| `id` and `ownerId` in the path | Positive whole number |
| Search `tag` | Required, 1 to 40 characters |

## Errors

Every error has the same shape. `errors` maps field or parameter names to messages, and is `{}` when no single field is to blame.

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": {"email": "must be a well-formed email address", "tags[1]": "must not be blank"}
}
```

| Status | When |
|---|---|
| 400 | Broken validation rule, malformed JSON, wrong parameter type, missing parameter |
| 404 | The profile, listing, owner or path does not exist |
| 405, 406, 415 | Unsupported method, response type or request content type |
| 409 | Another tutor already uses the email |
| 500 | Unexpected error. The response is always `Internal server error`; the cause is only in the server log |

## Examples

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

- Each entity has `CreateRequest`, `ReplaceRequest`, `PatchRequest`, `Response` and `PageResponse`. Controllers never accept or return entities.
- Requests have no `id`. The database generates it and it never changes.
- Offers take and return `ownerId` instead of the whole tutor.
- Request DTOs trim their own text, so the length rules apply to the trimmed value.
- Request tags are a list, so all submitted tags count towards the limit of 10. Exact repeats are stored once.
- Emails are stored in lowercase, so the unique column also blocks the same email in a different case.

## PATCH and null

| Sent | Result |
|---|---|
| Field left out | Old value stays |
| `{}` | 200, nothing changes |
| Field is `null` | 400, because every field is required |
| `"tags": []` | Tags are cleared |

This replaces the Lab 02 behaviour, where an explicit `null` was ignored.

## Verification results

Tested on 30 December 2026 with PostgreSQL 16 on a new database.

| Check | Observed |
|---|---|
| Postman collection, run twice | 77 requests and 211 assertions, 0 failures each time |
| Automated tests | 9 tests, 0 failures |
| Valid create, get, replace and patch on both modules | 201 for POST, 200 for the rest |
| Invalid POST, PUT and PATCH | 400 with field details, stored data unchanged |
| Invalid ID, page and size on every route that takes them | 400 naming the parameter |
| All five paged routes: first, last, empty and out-of-range pages | 200 with correct totals and flags |
| Search `JaVa` | Found `java` records; a profile tagged `Java` and `java` was returned and counted once |
| Missing profile, listing or owner | 404 |
| Duplicate email on POST, PUT and PATCH, including different case | 409, record unchanged |
| 20 creates at the same moment with one new email | One 201, nineteen 409 |
| Malformed JSON, wrong content type, unsupported method | 400, 415, 405 |
| Simulated unexpected exception (`unexpectedErrorReturnsSafe500`) | 500 with a safe message, cause only in the log |
| Stop and restart the app | Profiles and listings identical |

## Postman

Import `postman_collection.json` and run the whole collection in order. It covers every endpoint and error case, and creates new emails on each run.
