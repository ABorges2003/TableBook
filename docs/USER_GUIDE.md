# 🧭 TableBook user guide

This guide takes you from a fresh clone to trying the API in your browser. No Java or Spring knowledge needed: you only copy commands and click buttons in Swagger UI.

> 🚧 The project is built in phases. This guide only covers what works today. It grows as new features are added.

## 1. What is TableBook?

TableBook is the backend of a restaurant booking system. There is no website or app yet: you talk to it through **Swagger UI**, a page in your browser that lists every endpoint and lets you send requests with a click.

The idea in one picture:

1. A **restaurant** is registered (name, address, timezone, how long a meal lasts).
2. The restaurant has **tables** (number, how many seats, indoor or terrace).
3. *(coming in Phase 2)* Customers check free time slots and **book a table**. The same table can never be booked twice for the same time.

**Works today:** create, read, update and list restaurants and their tables.

**Coming next:**

- Phase 2: availability search and reservations.
- Phase 3: login with accounts and roles (customer, staff, manager).
- Phase 4: reservation states, cancellation and blocked dates.
- Phase 5 and later: manager stats, confirmation and reminder emails.

There is no login yet: every endpoint is open. Nothing can be deleted yet either.

## 2. What you need

| Tool | Why | Check it works |
|---|---|---|
| [Git](https://git-scm.com/downloads) | Clone the repository | `git --version` |
| [Java 21](https://adoptium.net/temurin/releases/?version=21) | Runs the API | `java -version` shows `21` |
| [Docker Desktop](https://www.docker.com/products/docker-desktop/) | Runs the PostgreSQL database | `docker --version` |

You do not need to install Maven: the project brings its own (`mvnw`).

## 3. Start the API

Run these in a terminal, inside the project folder.

**Step 1: get the code**

```bash
git clone <repository-url>
cd TableBook
```

**Step 2: create your local settings file**

The `.env` file holds the database user and password. The example values are fine on your machine.

```bash
# macOS / Linux / Git Bash
cp .env.example .env

# Windows PowerShell
Copy-Item .env.example .env
```

**Step 3: open Docker Desktop**

Start Docker Desktop and wait until it says it is running.

**Step 4: start the database**

```bash
docker compose up -d
```

This starts PostgreSQL in the background. Check it with `docker compose ps`: the `db` service should show `healthy`.

**Step 5: start the API**

```bash
# macOS / Linux / Git Bash
./mvnw spring-boot:run

# Windows PowerShell
.\mvnw spring-boot:run
```

The first run downloads dependencies and takes a few minutes. It is ready when you see `Started TablebookApplication`. The database tables are created automatically on startup.

## 4. Open Swagger UI

Go to **http://localhost:8080/swagger-ui.html**.

You will see the endpoints grouped by topic (**Restaurants**, **Tables**). To send a request:

1. Click an endpoint to open it.
2. Click **Try it out**.
3. Fill in the fields or the JSON body.
4. Click **Execute** and look at **Server response** below.

## 5. Try it: a restaurant and its tables

### Create a restaurant

Open `POST /restaurants`, click **Try it out** and use this body:

```json
{
  "name": "Tasca do Bairro",
  "address": "Rua das Flores 12, Lisboa",
  "timezone": "Europe/Lisbon",
  "mealDurationMinutes": 90
}
```

You get **201 Created**, a `Location` header with the URL of the new restaurant, and the restaurant itself:

```json
{
  "id": "3f6c1b2e-....",
  "name": "Tasca do Bairro",
  "address": "Rua das Flores 12, Lisboa",
  "timezone": "Europe/Lisbon",
  "mealDurationMinutes": 90
}
```

👉 **Copy the `id`.** Every id is a long random value (UUID), not `1`, `2`, `3`. You need it in the next requests.

Field rules:

| Field | Rule |
|---|---|
| `name` | Required, up to 120 characters |
| `address` | Required, up to 255 characters |
| `timezone` | Optional. Leave it out and it becomes `Europe/Lisbon`. Must be a real timezone name, spelled exactly (`Europe/Lisbon`, not `europe/lisbon`) |
| `mealDurationMinutes` | Required, from 1 to 480. How long one reservation lasts |

### Add tables

Open `POST /restaurants/{restaurantId}/tables`, paste the restaurant id in `restaurantId` and send:

```json
{
  "number": 1,
  "capacity": 4,
  "zone": "INDOOR"
}
```

You get **201 Created** with the table, its own `id` and the `restaurantId` it belongs to:

```json
{
  "id": "8a1d4c7f-....",
  "restaurantId": "3f6c1b2e-....",
  "number": 1,
  "capacity": 4,
  "zone": "INDOOR"
}
```

Add a few more, for example number `2` with `capacity` 2 on the `TERRACE`.

Field rules:

| Field | Rule |
|---|---|
| `number` | Required, from 1 to 999, unique within the restaurant |
| `capacity` | Required, from 1 to 30 seats |
| `zone` | Required, `INDOOR` or `TERRACE` (uppercase) |

### See them

| Endpoint | What you get |
|---|---|
| `GET /restaurants` | All restaurants, 20 per page, sorted by name |
| `GET /restaurants/{id}` | One restaurant |
| `GET /restaurants/{restaurantId}/tables` | The restaurant's tables, sorted by number |
| `GET /tables/{id}` | One table |

Lists come in pages:

```json
{
  "content": [ { "number": 1, "capacity": 4, "zone": "INDOOR", "...": "..." } ],
  "page": { "size": 20, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

Use `page` (starts at `0`), `size` and `sort` to change it, for example `sort=capacity,desc`. You can sort by any field of the response, such as `name` or `mealDurationMinutes` for restaurants and `number`, `capacity` or `zone` for tables.

### Change something

`PUT /restaurants/{id}` and `PUT /tables/{id}` replace all fields, so send the full body again with your changes. You get **200 OK** with the updated item.

Example: give table 1 six seats on the terrace with `PUT /tables/{id}`:

```json
{
  "number": 1,
  "capacity": 6,
  "zone": "TERRACE"
}
```

⚠️ On `PUT /restaurants/{id}`, if you leave out `timezone` it goes back to `Europe/Lisbon`.

## 6. When something goes wrong

Errors always come back in the same shape (a standard called *Problem Details*), so you can read what happened. `detail` tells you what went wrong:

```json
{
  "title": "Conflict",
  "status": 409,
  "detail": "Table number 1 already exists in this restaurant"
}
```

When fields are invalid, an `errors` list says which ones and why. For example, a restaurant with `"name": ""` and `"mealDurationMinutes": 0`:

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed",
  "errors": [
    { "field": "mealDurationMinutes", "message": "must be greater than 0" },
    { "field": "name", "message": "must not be blank" }
  ]
}
```

A few extra standard fields (such as `type`) may also appear.

Try these on purpose to see the rules at work:

| Try this | You get | `detail` says | Why |
|---|---|---|---|
| Create a second table with the same number in the same restaurant, or change a table to a number already in use | `409 Conflict` | `Table number 1 already exists in this restaurant` | Table numbers are unique per restaurant |
| Use an id that does not exist | `404 Not Found` | `Restaurant with id ... was not found` (or `Table with id ...`) | Nothing with that id |
| Use `abc` as an id | `400 Bad Request` | `Parameter 'id' has an invalid value` | An id must be a UUID |
| Send `"capacity": 0` or leave out `"name"` | `400 Bad Request` with an `errors` list | `Request validation failed` | Each invalid field is listed |
| Send `"capacity": 31`, `"number": 1000` or `"mealDurationMinutes": 500` | `400 Bad Request` with an `errors` list | `Request validation failed` | Over the limits in the field rules above |
| Send `"timezone": "Mars/Base"` | `400 Bad Request` with an `errors` list | `Request validation failed` | Must be a real timezone such as `Europe/Lisbon` |
| Send `"zone": "ROOFTOP"` or broken JSON | `400 Bad Request` | `Request body is missing or malformed` | Only `INDOOR` and `TERRACE` exist |
| List with `sort=colour` | `400 Bad Request` | `Cannot sort by 'colour': unknown property` | You can only sort by fields of the response |

The same table number in **two different** restaurants is allowed.

## 7. Stop everything

1. Stop the API with `Ctrl+C` in its terminal.
2. Stop the database:

```bash
docker compose down      # stops it, your data is kept
docker compose down -v   # stops it and deletes all data
```

## 8. Troubleshooting

| Problem | Fix |
|---|---|
| `DB_USER is not set, copy .env.example to .env` | You skipped step 2: create the `.env` file |
| API fails with `Could not resolve placeholder 'DB_URL'` | The `.env` file is missing or not in the project folder. Create it (step 2) and start the API from the project folder |
| API fails with `Connection refused` | The database is not running: open Docker Desktop and run `docker compose up -d` |
| API fails with `password authentication failed` | The database was first created with another password. Run `docker compose down -v`, then `docker compose up -d` (this deletes local data) |
| `Port 8080 is already in use` | Another program uses that port. Close it, or stop the other API instance |
| `java -version` does not show 21 | Install Java 21 and make sure `JAVA_HOME` points to it |
