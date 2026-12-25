# ScholarShare Backend

ScholarShare is a place where university students share their research papers.
Students upload papers, an admin checks them, and once a paper is approved everyone can find it,
rate it, save it and talk about it.

This folder is the REST API. The React website lives in `../scholarshare-frontend`.

## What people can do

- **Visitors** can search approved research and read the descriptions.
- **Students** can sign up (email or Google), upload papers, download, rate (1 to 5 stars), comment,
  like comments, save papers, and start discussion topics.
- **Admins** approve or reject uploads, manage categories, disable accounts and remove bad posts.
- Everyone gets a notification when something happens to their work (approved, rejected, new comment).

## Built with

| Part | Tool |
|------|------|
| Language | Java 21 |
| Framework | Spring Boot 4 (Web, Security, Data JPA, Validation) |
| Database | MySQL 8 (TiDB Cloud in production) |
| Login | JWT tokens, Google Sign-In |
| Mapping | MapStruct (entity to DTO) |
| Less boilerplate | Lombok |
| Tests | JUnit 5, Mockito, H2 in-memory database |

## How to run it

You need **JDK 21**. Maven is not needed, the project brings its own (`mvnw`).

1. **Start the API**

   ```bash
   ./mvnw spring-boot:run        # on Windows: mvnw.cmd spring-boot:run
   ```

   All settings are in one file: `src/main/resources/application.yaml`.
   It already points to the TiDB Cloud database, so you only need internet.

2. **Check that it works:** open <http://localhost:8080/api/actuator/health>. You should see `{"status":"UP"}`.

3. **Run the frontend** (in `../scholarshare-frontend`): `npm install` and then `npm run dev`.

**Using your own MySQL instead of TiDB?** Run `mysql -u root -p < scholarshare_queries.sql`.
It creates the `scholarshare_db` database with sample data (be careful: it deletes an existing one).
Then change `url`, `username` and `password` under `spring.datasource` in `application.yaml`.

Sample accounts from the SQL file:

| Email | Password | Role |
|-------|----------|------|
| admin@scholarshare.com | Admin@12345 | Admin |
| may@uni.edu | Student@123 | Student |
| hnin@uni.edu | Student@123 | Student (disabled, cannot log in) |

**Tests:** `./mvnw test`. They use an in-memory database, so they never touch the real one.

**Postman:** import the files in the `postman/` folder to try every endpoint.

## How the code is organized

A request always goes the same way:

```
Controller  ->  Service  ->  Repository  ->  Database
   (HTTP)      (rules)       (Spring Data JPA)
```

| Folder | What is inside |
|--------|----------------|
| `controllers/` | Receive the HTTP request and send back JSON. No business logic here. |
| `services/` | The rules of the app (who can do what, what happens on upload, approve, delete...). |
| `repositories/` | Database access with Spring Data method names only (no hand-written queries). |
| `entities/` | The database tables as Java classes. |
| `dto/` | What the client sends (`requests/`) and what it gets back (`responses/`). |
| `mappers/` | MapStruct mappers that turn entities into response DTOs. |
| `securities/` | JWT login filter and "who is calling" helper. |
| `configs/` | Security rules, CORS, and startup data (first admin, default categories). |
| `exceptions/` | One place that turns every error into the same JSON shape. |
| `utils/` | Small helpers: file and image checks, paging. |

A few choices worth knowing:

- Files and photos are stored in the database. The big bytes live in their own one-to-one tables
  (`research_file_contents`, `research_images`, `user_avatars`, `category_images`),
  so normal pages never load them.
- Every response has the same shape: `{ "success": true, "message": "...", "data": ... }`.
- Every URL starts with `/api`, for example `POST /api/auth/login`.

## Deploying

The project is ready to run on a small server (512 MB RAM is enough).

- **Database:** a MySQL-compatible cloud database. We use TiDB Cloud.
  Create the tables once with `scholarshare_queries.sql`. Hibernate only checks the tables, it never changes them.
- **Backend:** build the Docker image with the included `Dockerfile` and run it on any host that runs
  containers (Render, Railway, a VPS...). The host's `PORT` variable is used automatically.

  ```bash
  docker build -t scholarshare-backend .
  docker run -p 8080:8080 scholarshare-backend
  ```

- **Frontend:** run `npm run build` and upload the `dist/` folder to a static host (Vercel, Netlify...).
  Set `VITE_API_BASE_URL` to your backend address, for example `https://your-api.com/api`.
- **CORS:** add the frontend address to `app.cors.allowed-origins` in `application.yaml`,
  otherwise the browser blocks the calls.

**Upgrading an older database** (one that still has `research_files.file_data`):
run the steps at the end of `scholarshare_queries.sql` once before starting the new version.
