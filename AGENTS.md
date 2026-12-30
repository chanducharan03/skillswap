# SkillSwap — Persistent Agent Rules & Coding Standards (`AGENTS.md`)

> This file defines mandatory engineering standards, architecture guardrails, and documentation rules for all AI agents and contributors working on **SkillSwap** across sessions.

---

## 1. Repository Layout

- **Workspace root:** `c:\chand\a_project\`
- **SkillSwap backend:** `backend/` — Clean monolithic Spring Boot 3.x REST API (Maven, Java 21+).
- **SkillSwap frontend:** `frontend/` — React.js + Tailwind CSS Single-Page Application (Vite).
- **Root docs:** `AGENTS.md` (this file) and `PROJECT_GUIDE.md` (living architecture & learning documentation).

---

## 2. Tech Stack

| Layer | Technology |
|---|---|
| Backend Language | Java 21+ |
| Backend Framework | Spring Boot 3.x (Spring Web, Spring Data JPA / Hibernate, Spring Security, Spring Validation) |
| Authentication | Stateless JWT via JJWT (`io.jsonwebtoken`) + BCrypt password hashing |
| Database | MySQL 8.x (`skillswap_db`) |
| Build Tool | Maven (`backend/pom.xml`) |
| API Documentation | Springdoc OpenAPI (Swagger UI) |
| Backend Testing | JUnit 5 + Mockito |
| Frontend | React.js + Tailwind CSS (`frontend/`) |

---

## 3. Mandatory Java 21+ Coding Standards

1. **Java `record` DTOs:** Use `record` classes for **all** Request and Response DTOs (`dto/request/*`, `dto/response/*`). Annotate request records with Jakarta Bean Validation (`@NotBlank`, `@Email`, `@Size`, `@Min`, `@Max`, `@NotNull`, etc.).
2. **Text Blocks (`"""`):** Use Java text blocks for all multi-line JPQL and native SQL queries inside Spring Data repositories.
3. **Switch Expressions:** Use exhaustive Java 21 switch expressions (`switch (x) { case ... -> ...; }`) for state machine transitions (e.g., `SwapStatus` transitions) and scoring/mapping logic.
4. **No Boilerplate Leaks:** Prefer constructor injection (`private final ...` fields) over field `@Autowired` injection. Keep controllers thin — delegate business logic and transaction boundaries to `@Service` classes.
5. **Clean Naming:** Package root is `com.skillswap`. Organize cleanly into `config`, `security`, `entity`, `entity.enums`, `repository`, `dto.request`, `dto.response`, `service`, `controller`, `exception`, and `mapper` (or explicit static mapper helpers).

---

## 4. Mandatory JPA, Hibernate & MySQL Best Practices

1. **Never Expose `@Entity` Objects:** REST controllers must **never** accept or return `@Entity` classes directly. Always convert between DTOs and entities.
2. **Disable Open-Session-In-View:** Always set `spring.jpa.open-in-view=false` in `application.yml` / `application.properties` so lazy loading never silently triggers database queries during JSON serialization.
3. **Lazy Loading + Explicit Fetching:** Default **every** `@ManyToOne` (and `@OneToOne` where appropriate) relationship to `FetchType.LAZY`. Use explicit `JOIN FETCH` queries (or entity graphs) in repositories to prevent N+1 query problems.
4. **String Enums Only:** Always annotate enum fields with `@Enumerated(EnumType.STRING)` — never `ORDINAL`.
5. **Transactional Boundaries:** Annotate multi-step database writes (e.g., saving a `Review` and recalculating the reviewee's `avg_rating`, or creating/updating interdependent records) with `@Transactional`. Mark read-only service methods with `@Transactional(readOnly = true)` where appropriate.
6. **Schema Normalization & Indexing:**
   - Maintain a single normalized `user_skills` join table with `skill_type` (`OFFERED` / `REQUESTED`), `proficiency_level` (`BEGINNER` / `INTERMEDIATE` / `EXPERT`), unique constraint `(user_id, skill_id, type)`, and composite index `(skill_id, type)` to accelerate mutual matching queries.
   - Use explicit foreign key names, unique constraints, and `BIGINT` surrogate primary keys (`GenerationType.IDENTITY`).
   - Use UTC timestamps (`Instant` or `LocalDateTime` stored consistently) and track `created_at` / `updated_at`.
7. **Secrets & Config:** Externalize database credentials and JWT signing secret via environment variables with safe local-dev defaults only in documentation/dev profile. Never hardcode real production secrets.

---

## 5. Error Handling, Security & OpenAPI Standards

1. **Global Exception Handling:** Use a single `@RestControllerAdvice` (`GlobalExceptionHandler`) returning a consistent error DTO (`record ErrorResponse(...)`) with clean HTTP status codes:
   - `400 Bad Request` — Validation failures, invalid state transitions, malformed input
   - `401 Unauthorized` — Missing/invalid/expired JWT, bad credentials
   - `403 Forbidden` — Authenticated user lacks permission for the target resource/action
   - `404 Not Found` — Missing entity lookup
   - `409 Conflict` — Duplicate email, duplicate user skill, conflicting swap state
   - `500 Internal Server Error` — Safe generic message (no stack trace leaked to client)
2. **Stateless Security Filter Chain:** Disable HTTP sessions (`SessionCreationPolicy.STATELESS`), disable CSRF for stateless Bearer JWT API, configure CORS cleanly for the React frontend origin, hash passwords with `BCryptPasswordEncoder`, and authenticate requests via a `OncePerRequestFilter`.
3. **OpenAPI / Swagger UI:** Keep `@Tag`, `@Operation`, `@ApiResponses`, and Bearer JWT `@SecurityScheme` annotations accurate whenever controllers or DTOs change.
4. **Testing:** Write focused JUnit 5 + Mockito unit tests covering business rules, matching score calculations, state machine valid/invalid transitions, and edge cases.

---

## 6. Mandatory Living Documentation Rule (`PROJECT_GUIDE.md`)

> **Every time you create, modify, or refactor a feature, entity, endpoint, security rule, test, or architectural component, you MUST update `PROJECT_GUIDE.md` in the same turn so it always reflects the exact state of the codebase.**

When updating `PROJECT_GUIDE.md`:
1. Keep the **Live File & Directory Structure** tree synchronized with actual files in `backend/` and `frontend/`. Mark planned-but-unbuilt items clearly as `[Planned — Phase X]` and remove that tag the moment the file is created.
2. Keep the **Database Schema & Relationships** section synchronized with the exact entity columns, constraints, and indexes.
3. Update the **Core & Surrounding Concepts Deep Dive** with **exact annotated code snippets** copied from real project files and exact relative file paths. Never present hypothetical code as implemented.
4. Keep the **API Endpoint Reference** synchronized with actual controller mappings, auth requirements, request/response JSON shapes, and HTTP status codes.
5. Keep the **Setup, Run & Testing Guide** accurate and runnable.
6. Write explanations clearly enough for any teammate, reviewer, or interviewer to follow both **what** each piece does, **why** it is designed that way, and **surrounding concepts** connected to it.

---

## 7. Phased Execution Workflow

- **Phase 1:** `AGENTS.md`, initial `PROJECT_GUIDE.md`, `backend/` Spring Boot Maven skeleton, MySQL config (`skillswap_db`), all 6 JPA entities (`User`, `Skill`, `UserSkill`, `SwapRequest`, `Session`, `Review`) + enums, Spring Data repositories, global exception handler, and stateless JWT authentication (register/login/profile).
- **Phase 2:** Skill CRUD (`OFFERED` / `REQUESTED` + proficiency), Mutual Matching Algorithm (custom query + Java Streams weighted scoring), and JUnit 5 + Mockito unit tests for `MatchingService` and `SwapRequestService`.
- **Phase 3:** Swap Request workflow (state machine using Java 21 switch expressions), Session scheduling, transactional Reviews (atomic `avg_rating` recalculation), and Swagger/OpenAPI annotations verification.
- **Phase 4:** Clean 4-page React.js + Tailwind CSS SPA (`frontend/`): Auth, Profile & Skills, Match Explorer, and My Swaps & Sessions.
