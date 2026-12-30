# SkillSwap — Living Architecture & Engineering Guide (`PROJECT_GUIDE.md`)

> **Status:** **All 4 Phases Complete** — Full-stack **SkillSwap** (Spring Boot 3.4.5 + MySQL + React 19 + Tailwind CSS) built and verified!
> **Living Document Rule:** This guide is updated in the same turn as every code, schema, endpoint, or architectural change (see [AGENTS.md](file:///c:/chand/a_project/AGENTS.md)).

---

## 1. Project Overview & Problem Statement

### What Problem Does SkillSwap Solve?
Learning a new skill—or getting help from someone experienced—usually costs money, even when you already have valuable knowledge of your own to share. **SkillSwap** is a cashless, peer-to-peer skill exchange platform built on a *double-coincidence-of-wants* model:

- **User A** *offers* **Java** (`EXPERT`) and *requests* **Graphic Design** (`BEGINNER`).
- **User B** *offers* **Graphic Design** (`INTERMEDIATE`) and *requests* **Java** (`INTERMEDIATE`).
- SkillSwap automatically discovers this **mutual match**, ranks compatible partners by skill match, rating, and proficiency, lets them manage a strict swap lifecycle (`PENDING` → `ACCEPTED` → `COMPLETED`), schedule live sessions, and leave 1–5 star reviews that dynamically update each user's reputation.

### How the Full-Stack Flow Works End-to-End
1. A user registers or logs in from the **React + Tailwind SPA** (`frontend/`).
2. Spring Security validates credentials against BCrypt hashes in **MySQL** and returns a signed, stateless **JWT**.
3. The SPA sends `Authorization: Bearer <jwt>` on protected API calls.
4. Users declare skills they **OFFER** and **REQUEST** with proficiency levels (`BEGINNER`, `INTERMEDIATE`, `EXPERT`).
5. Opening **Match Explorer** triggers a two-stage **Mutual Matching Algorithm**:
   - **Database Layer:** One indexed SQL/JPQL self-join finds candidates who both offer what you need *and* need what you offer.
   - **Service Layer:** Java Streams compute a deterministic weighted score and sort candidates highest-first.
6. Users send a **Swap Request**, progress it through a validated **State Machine**, schedule **Sessions** once accepted, and submit **Reviews** that atomically recalculate the reviewee's `avg_rating` inside a single `@Transactional` database boundary.

---

## 2. High-Level Architecture

SkillSwap uses a clean **Monolithic REST API** (`backend/`) paired with a **Single-Page Application** (`frontend/`).

### Request Lifecycle (Layered Architecture)

```mermaid
flowchart LR
    React["React SPA\n(frontend/)"] -->|"HTTP/JSON + Bearer JWT"| Filter["JwtAuthenticationFilter\n(OncePerRequestFilter)"]
    Filter --> Controller["@RestController\n(DTOs + Validation)"]
    Controller --> Service["@Service\n(Business Rules & @Transactional)"]
    Service --> Repo["Spring Data JPA Repository\n(JOIN FETCH + Custom Queries)"]
    Repo --> DB[("MySQL 8\nskillswap_db")]
    Controller -.->|"Exceptions"| Advice["@RestControllerAdvice\n(GlobalExceptionHandler)"]
```

- **Controller Layer:** Thin HTTP boundary. Validates incoming Java `record` Request DTOs with `@Valid`, calls the service layer, and returns Response DTOs. Never touches `@Entity` objects or business rules.
- **Service Layer:** Owns business logic, ownership/authorization checks, state machine transitions, scoring logic, and `@Transactional` boundaries.
- **Repository Layer:** Spring Data JPA interfaces using explicit `JOIN FETCH` queries and Java 21 text blocks (`"""`) for readable multi-line JPQL/SQL.
- **Global Exception Handler:** `@RestControllerAdvice` intercepts domain, validation, and security-related exceptions and returns uniform JSON errors with accurate HTTP status codes.

### Security Filter Chain (Stateless JWT)

```mermaid
flowchart TD
    Req["Incoming HTTP Request"] --> CORS["CORS Filter\n(Allow React Origin)"]
    CORS --> JWTFilter["JwtAuthenticationFilter\n(Extract & Verify Bearer Token)"]
    JWTFilter -->|"Valid JWT"| SecCtx["Populate SecurityContextHolder\n(UserDetails + Roles)"]
    JWTFilter -->|"No/Invalid JWT"| Anon["Leave Context Empty"]
    SecCtx --> AuthRules["Authorization Rules\n(/api/auth/**, Swagger = permitAll;\n/api/** = authenticated)"]
    Anon --> AuthRules
    AuthRules -->|"Denied"| Entry["401 Unauthorized\n(JSON Error Response)"]
    AuthRules -->|"Allowed"| Ctrl["Target @RestController"]
```

### Key Architectural Decisions

| Decision | Why It Was Chosen |
|---|---|
| Monolithic REST API + Separate SPA | Simplifies local development, ACID transactions, and deployment while keeping a clean API contract (Swagger/OpenAPI). |
| Java `record` DTOs | Immutable by default, zero boilerplate, clear API boundary decoupled from database schema. |
| `spring.jpa.open-in-view=false` | Prevents hidden database queries during JSON serialization and makes lazy-loading bugs fail fast in dev/test. |
| Normalized `user_skills` join table | Single source of truth for both `OFFERED` and `REQUESTED` skills with composite index `(skill_id, type)` for fast mutual matching. |
| Stateless JWT (no HTTP session) | Horizontally scalable REST API with explicit cryptographic authentication on every request. |
| `@Transactional` rating updates | Guarantees review insertion and `avg_rating` recalculation succeed or roll back together. |

---

## 3. Live File & Directory Structure

> Files tagged `[Planned — Phase X]` are part of the approved design blueprint and have not been created yet.

```text
c:\chand\a_project\
├── .github/workflows/ci.yml                           # GitHub Actions CI (backend mvn test + frontend build)
├── .gitignore                                         # Excludes target/, node_modules/, dist/, .env*, IDEs
├── AGENTS.md                                          # Persistent coding standards & living-doc rules
├── PROJECT_GUIDE.md                                   # This living architecture & learning guide
├── README.md                                          # Repository overview, quick start & deployment notes
│
├── backend/                                           # Spring Boot 3.4.5 Maven API (Java 21 target)
│   ├── .env.example                                   # Safe template for backend environment variables
│   ├── pom.xml                                        # Dependencies (Spring Web, JPA, Security, JJWT 0.12.6, MySQL, Springdoc, Test)
│   └── src/
│       ├── main/
│       │   ├── java/com/skillswap/
│       │   │   ├── SkillSwapApplication.java          # Spring Boot entry point
│       │   │   ├── config/
│       │   │   │   ├── SecurityConfig.java            # Stateless SecurityFilterChain, BCrypt, CORS
│       │   │   │   └── OpenApiConfig.java             # Swagger/OpenAPI Bearer JWT scheme
│       │   │   ├── security/
│       │   │   │   ├── JwtService.java                # JJWT 0.12.x token generation & validation
│       │   │   │   ├── JwtAuthenticationFilter.java   # OncePerRequestFilter for Bearer tokens
│       │   │   │   ├── CustomUserDetailsService.java  # Loads UserDetails by email
│       │   │   │   └── RestAuthenticationEntryPoint.java # Clean JSON 401 responses
│       │   │   ├── entity/
│       │   │   │   ├── enums/
│       │   │   │   │   ├── SkillType.java             # OFFERED, REQUESTED
│       │   │   │   │   ├── ProficiencyLevel.java      # BEGINNER, INTERMEDIATE, EXPERT (+ bonusScore switch)
│       │   │   │   │   └── SwapStatus.java            # PENDING, ACCEPTED, REJECTED, COMPLETED, CANCELLED (+ canTransitionTo switch)
│       │   │   │   ├── User.java                      # Platform account, bio, avg_rating, review_count
│       │   │   │   ├── Skill.java                     # Canonical skill catalog
│       │   │   │   ├── UserSkill.java                 # Normalized join table + composite index (skill_id, type)
│       │   │   │   ├── SwapRequest.java               # Swap proposal & status state machine
│       │   │   │   ├── Session.java                   # Scheduled session for accepted swaps
│       │   │   │   └── Review.java                    # 1-5 star feedback per completed swap
│       │   │   ├── repository/
│       │   │   │   ├── projection/
│       │   │   │   │   ├── MutualMatchRow.java        # Typed JPQL projection record for mutual matches
│       │   │   │   │   └── RatingSummary.java         # Typed JPQL aggregate record (AVG, COUNT)
│       │   │   │   ├── UserRepository.java            # Lookup by email, existsByEmail
│       │   │   │   ├── SkillRepository.java           # Catalog search/lookup (case-insensitive)
│       │   │   │   ├── UserSkillRepository.java       # JOIN FETCH + indexed mutual match self-join query
│       │   │   │   ├── SwapRequestRepository.java     # JOIN FETCH participant/skill queries
│       │   │   │   ├── SessionRepository.java         # Sessions ordered by scheduledAt
│       │   │   │   └── ReviewRepository.java          # JOIN FETCH reviews & RatingSummary aggregate query
│       │   │   ├── dto/
│       │   │   │   ├── request/
│       │   │   │   │   ├── RegisterRequest.java       # POST /api/auth/register
│       │   │   │   │   ├── LoginRequest.java          # POST /api/auth/login
│       │   │   │   │   ├── UpdateProfileRequest.java  # PUT /api/users/me
│       │   │   │   │   ├── CreateSkillRequest.java    # POST /api/skills
│       │   │   │   │   ├── CreateUserSkillRequest.java # POST /api/user-skills
│       │   │   │   │   ├── UpdateUserSkillRequest.java # PUT /api/user-skills/{id}
│       │   │   │   │   ├── CreateSwapRequest.java     # POST /api/swaps
│       │   │   │   │   ├── UpdateSwapStatusRequest.java # PATCH /api/swaps/{id}/status
│       │   │   │   │   ├── CreateSessionRequest.java  # POST /api/swaps/{swapId}/sessions
│       │   │   │   │   └── CreateReviewRequest.java   # POST /api/swaps/{swapId}/reviews
│       │   │   │   └── response/
│       │   │   │       ├── AuthResponse.java          # Bearer token + expiry + UserProfileResponse
│       │   │   │       ├── UserProfileResponse.java   # Safe public/self profile DTO (no passwordHash)
│       │   │   │       ├── SkillResponse.java         # Canonical skill catalog DTO
│       │   │   │       ├── UserSkillResponse.java     # User skill + proficiency DTO
│       │   │   │       ├── MatchResponse.java         # Ranked mutual match + score breakdown DTO
│       │   │   │       ├── SwapRequestResponse.java   # Swap proposal DTO
│       │   │   │       ├── SessionResponse.java       # Scheduled session DTO
│       │   │   │       └── ReviewResponse.java        # Review feedback DTO
│       │   │   ├── exception/
│       │   │   │   ├── ErrorResponse.java             # Standard JSON error record
│       │   │   │   ├── ResourceNotFoundException.java # Maps to 404
│       │   │   │   ├── ConflictException.java         # Maps to 409
│       │   │   │   ├── InvalidStateTransitionException.java # Maps to 400
│       │   │   │   ├── ForbiddenActionException.java  # Maps to 403
│       │   │   │   └── GlobalExceptionHandler.java    # @RestControllerAdvice handler
│       │   │   ├── service/
│       │   │   │   ├── AuthService.java               # Register & login with BCrypt + JWT
│       │   │   │   ├── UserService.java               # View & update profile
│       │   │   │   ├── SkillService.java              # Catalog + user OFFERED/REQUESTED CRUD
│       │   │   │   ├── MatchingService.java           # Weighted scoring via Java Streams
│       │   │   │   ├── SwapRequestService.java        # Lifecycle transitions & actor authorization
│       │   │   │   ├── SessionService.java            # Scheduling sessions for ACCEPTED swaps
│       │   │   │   └── ReviewService.java             # @Transactional review + atomic avg_rating recalc
│       │   │   └── controller/
│       │   │       ├── AuthController.java            # /api/auth/*
│       │   │       ├── UserController.java            # /api/users/*
│       │   │       ├── SkillController.java           # /api/skills & /api/user-skills/*
│       │   │       ├── MatchController.java           # /api/matches
│       │   │       ├── SwapRequestController.java     # /api/swaps/*
│       │   │       ├── SessionController.java         # /api/swaps/{swapId}/sessions
│       │   │       └── ReviewController.java          # /api/swaps/{swapId}/reviews & /api/users/{userId}/reviews
│       │   └── resources/
│       │       └── application.yml                    # MySQL env config, open-in-view=false, JWT & Swagger config
│       └── test/java/com/skillswap/service/
│           ├── MatchingServiceTest.java               # JUnit 5 + Mockito scoring, dedup & tie-break tests
│           ├── SwapRequestServiceTest.java            # JUnit 5 + Mockito state machine & authorization tests
│           ├── SessionServiceTest.java                # JUnit 5 + Mockito session guard tests
│           └── ReviewServiceTest.java                 # JUnit 5 + Mockito atomic rating recalc tests
│
└── frontend/                                          # React 19 + Tailwind CSS v3 SPA (Vite)
    ├── .env.example                                   # Optional VITE_API_BASE_URL template for production
    ├── package.json                                   # Dependencies (React 19, Router 7, Tailwind 3, Vite 6)
    ├── vite.config.js                                 # Dev server on :5173 with /api proxy to :8080
    ├── tailwind.config.js                             # Custom brand indigo palette & content globs
    ├── postcss.config.js                              # Tailwind + Autoprefixer PostCSS pipeline
    ├── index.html                                     # SPA HTML shell
    └── src/
        ├── main.jsx                                   # React root with BrowserRouter & AuthProvider
        ├── index.css                                  # Tailwind base + shared .card/.btn/.input classes
        ├── App.jsx                                    # Route definitions & ProtectedRoute wrapper
        ├── api/
        │   └── client.js                              # fetch wrapper attaching Bearer JWT & structured errors
        ├── context/
        │   └── AuthContext.jsx                        # JWT persistence in localStorage + /api/users/me hydration
        ├── components/
        │   ├── Navbar.jsx                             # Sticky header, mobile nav, user rating & sign out
        │   ├── ProtectedRoute.jsx                     # Redirects unauthenticated users to /auth
        │   └── Badges.jsx                             # StatusBadge, ProficiencyBadge & StarRating
        └── pages/
            ├── AuthPage.jsx                           # Split login/register page with validation errors
            ├── ProfileSkillsPage.jsx                  # Bio, avg_rating, catalog & OFFERED/REQUESTED CRUD, reviews
            ├── MatchExplorerPage.jsx                  # Ranked mutual matches + score breakdown + swap modal
            └── MySwapsSessionsPage.jsx                # Tabs, state machine actions, session scheduler & reviews
```

---

## 4. Database Schema & Relationships

Target database: **`skillswap_db`** (MySQL 8.x, InnoDB, UTF-8 `utf8mb4`).

### Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ USER_SKILLS : "declares"
    SKILLS ||--o{ USER_SKILLS : "categorized by"
    USERS ||--o{ SWAP_REQUESTS : "sends (requester)"
    USERS ||--o{ SWAP_REQUESTS : "receives (receiver)"
    SKILLS ||--o{ SWAP_REQUESTS : "offered_skill"
    SKILLS ||--o{ SWAP_REQUESTS : "requested_skill"
    SWAP_REQUESTS ||--o{ SESSIONS : "schedules"
    SWAP_REQUESTS ||--o{ REVIEWS : "produces"
    USERS ||--o{ REVIEWS : "writes (reviewer)"
    USERS ||--o{ REVIEWS : "receives (reviewee)"

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        text bio
        decimal avg_rating
        int review_count
        timestamp created_at
        timestamp updated_at
    }
    SKILLS {
        bigint id PK
        varchar name UK
        varchar category
    }
    USER_SKILLS {
        bigint id PK
        bigint user_id FK
        bigint skill_id FK
        enum type "OFFERED | REQUESTED"
        enum proficiency "BEGINNER | INTERMEDIATE | EXPERT"
        timestamp created_at
    }
    SWAP_REQUESTS {
        bigint id PK
        bigint requester_id FK
        bigint receiver_id FK
        bigint offered_skill_id FK
        bigint requested_skill_id FK
        text message
        enum status "PENDING | ACCEPTED | REJECTED | COMPLETED | CANCELLED"
        timestamp created_at
        timestamp updated_at
    }
    SESSIONS {
        bigint id PK
        bigint swap_request_id FK
        datetime scheduled_at
        int duration_minutes
        varchar meeting_link
        text notes
        timestamp created_at
    }
    REVIEWS {
        bigint id PK
        bigint swap_request_id FK
        bigint reviewer_id FK
        bigint reviewee_id FK
        int rating "1..5"
        text comment
        timestamp created_at
    }
```

### Tables, Constraints & Indexes

| Table | Key Columns | Constraints & Indexes |
|---|---|---|
| `users` | `id`, `name`, `email`, `password_hash`, `bio`, `avg_rating` (`DECIMAL(3,2)`), `review_count`, `created_at`, `updated_at` | `PK(id)`, `UNIQUE(email)` |
| `skills` | `id`, `name`, `category` | `PK(id)`, `UNIQUE(name)` |
| `user_skills` | `id`, `user_id`, `skill_id`, `type` (`STRING` enum), `proficiency` (`STRING` enum), `created_at` | `PK(id)`, `FK(user_id → users.id)`, `FK(skill_id → skills.id)`, `UNIQUE(user_id, skill_id, type)`, **`INDEX idx_user_skills_skill_type (skill_id, type)`** |
| `swap_requests` | `id`, `requester_id`, `receiver_id`, `offered_skill_id`, `requested_skill_id`, `message`, `status` (`STRING` enum), `created_at`, `updated_at` | `PK(id)`, FKs to `users` & `skills`, `INDEX(requester_id, status)`, `INDEX(receiver_id, status)` |
| `sessions` | `id`, `swap_request_id`, `scheduled_at`, `duration_minutes`, `meeting_link`, `notes`, `created_at` | `PK(id)`, `FK(swap_request_id → swap_requests.id)` |
| `reviews` | `id`, `swap_request_id`, `reviewer_id`, `reviewee_id`, `rating`, `comment`, `created_at` | `PK(id)`, FKs to `swap_requests` & `users`, `UNIQUE(swap_request_id, reviewer_id)` (prevents duplicate reviews by the same participant on one swap), `CHECK (rating BETWEEN 1 AND 5)` |

### Why This Schema Is Normalized This Way
1. **Single `user_skills` table instead of `offered_skills` + `requested_skills`:** Eliminates duplicated columns, keeps proficiency tracking identical for both directions, and lets the mutual matching query perform a clean self-join on a single indexed table.
2. **Composite index `(skill_id, type)`:** When finding everyone who `OFFERED` a skill User A `REQUESTED`, MySQL satisfies the lookup via an index range scan on `(skill_id, type)` instead of scanning the whole `user_skills` table.
3. **Canonical `skills` table:** Prevents free-text mismatches like `"Java"`, `"java "`, and `"Core Java"` from breaking exact matching.
4. **Denormalized `avg_rating` + `review_count` on `users`:** Read-heavy endpoints (Match Explorer, Profiles) read `avg_rating` in O(1) without aggregating `reviews` on every request; write-rare review submissions recalculate it atomically inside `@Transactional`.
5. **`@Enumerated(EnumType.STRING)` everywhere:** Reordering or adding enum constants never corrupts existing rows (unlike `ORDINAL`, which silently shifts integer mappings).

---

## 5. Core & Surrounding Concepts Deep Dive

> As each class is implemented in Phases 1–4, the `[Planned Blueprint]` snippets below will be replaced with the **exact annotated code** from the live repository files.

### 5.1 DTO Pattern with Java 21 `record`s
- **What it is & Why it matters:** A Data Transfer Object (DTO) separates your external HTTP JSON contract from your internal JPA `@Entity` database model. Returning entities directly risks leaking `password_hash`, triggering `LazyInitializationException`s (when `open-in-view=false`), causing infinite JSON recursion on bidirectional relations, and breaking API clients when columns change. Java 21 `record`s make DTOs concise, immutable, and self-documenting.
- **Surrounding Concepts:**
  - **Mass Assignment Vulnerability:** Accepting an `@Entity` in `@RequestBody` lets attackers inject fields like `avgRating: 5.0` or `id: 1`. Dedicated Request DTOs prevent this.
  - **Jakarta Bean Validation (`@Valid`):** Declarative annotations (`@NotBlank`, `@Email`, `@Min(1)`, `@Max(5)`) reject bad payloads before reaching the service layer.
  - **OpenAPI Schema Clarity:** Springdoc automatically derives Swagger request/response schemas from `record` components and validation annotations.
- **Exact Code Reference:** `backend/src/main/java/com/skillswap/dto/response/UserProfileResponse.java`
  ```java
  public record UserProfileResponse(
          Long id,
          String name,
          String email,
          String bio,
          BigDecimal avgRating,
          int reviewCount,
          Instant createdAt
  ) {
      public static UserProfileResponse from(User user) {
          return new UserProfileResponse(
                  user.getId(),
                  user.getName(),
                  user.getEmail(),
                  user.getBio(),
                  user.getAvgRating(),
                  user.getReviewCount(),
                  user.getCreatedAt()
          );
      }
  }
  ```

### 5.2 Stateless JWT Authentication
- **What it is & Why it matters:** After login, the server signs a compact JSON Web Token containing the user's identity (`sub` = email/userId), issued-at (`iat`), and expiration (`exp`). On every subsequent request, the client includes `Authorization: Bearer <token>`. Because the server verifies the HMAC signature using its secret key, no server-side session lookup is required.
- **Surrounding Concepts:**
  - **BCrypt Password Hashing:** A slow, salted adaptive hashing algorithm (`BCryptPasswordEncoder`). Two identical passwords produce different hashes because each gets a random salt, defending against rainbow tables and brute force.
  - **Stateless vs. Stateful Sessions:** Stateful apps store session IDs in server RAM/Redis (easy immediate revocation, harder horizontal scaling). Stateless JWTs scale effortlessly across nodes, though revocation requires short expirations or a denylist/refresh-token pattern.
  - **Spring Security `OncePerRequestFilter`:** Guarantees our JWT extraction/validation filter executes *at most once* per HTTP request, even across internal forwards, populating `SecurityContextHolder` before authorization checks run.
  - **CORS vs. CSRF:** Stateless Bearer-header APIs aren't automatically sent by browsers like cookies, so CSRF protection is disabled while CORS strictly restricts which browser origins may call the API.
- **Exact Code Reference:** `backend/src/main/java/com/skillswap/security/JwtAuthenticationFilter.java` (paired with `JwtService.java` and `SecurityConfig.java`)
  ```java
  @Override
  protected void doFilterInternal(
          @NonNull HttpServletRequest request,
          @NonNull HttpServletResponse response,
          @NonNull FilterChain filterChain
  ) throws ServletException, IOException {
      String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
      if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
          filterChain.doFilter(request, response);
          return;
      }

      String jwt = authHeader.substring(BEARER_PREFIX.length()).trim();
      try {
          String email = jwtService.extractEmail(jwt);
          if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
              UserDetails userDetails = userDetailsService.loadUserByUsername(email);
              if (jwtService.isTokenValid(jwt, userDetails.getUsername())) {
                  UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                          userDetails, null, userDetails.getAuthorities()
                  );
                  authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                  SecurityContextHolder.getContext().setAuthentication(authToken);
              }
          }
      } catch (JwtException | IllegalArgumentException ex) {
          SecurityContextHolder.clearContext();
      }
      filterChain.doFilter(request, response);
  }
  ```

### 5.3 Hibernate N+1 Prevention (`FetchType.LAZY`, `JOIN FETCH`, `open-in-view=false`)
- **What it is & Why it matters:** The **N+1 query problem** happens when loading `N` parent records (e.g., 20 `SwapRequest`s) executes 1 query, and then accessing a lazy relation (`swap.getRequester().getName()`) inside a loop executes `N` more queries (21 round-trips!). Setting `@ManyToOne(fetch = FetchType.LAZY)` avoids accidentally eager-loading huge object graphs everywhere, while explicit `JOIN FETCH` loads exactly the associations a specific query needs in **1 single SQL JOIN**.
- **Surrounding Concepts:**
  - **`spring.jpa.open-in-view=false`:** By default, Spring Boot leaves the Hibernate `EntityManager` open until HTTP view/JSON serialization finishes, masking lazy-load N+1 queries in controllers. Disabling it forces all required data to be fetched cleanly inside the `@Transactional` service/repository boundary.
  - **Cartesian Product Trap:** `JOIN FETCH` is ideal for `@ManyToOne` / `@OneToOne` links. Fetching multiple `List`/`Set` collections simultaneously can multiply row counts and trigger Hibernate `MultipleBagFetchException`.
  - **Alternative Approaches:** `@EntityGraph`, Spring Data projections, or batch fetching (`@BatchSize`) for pagination-heavy queries.
- **Exact Code Reference:** `backend/src/main/java/com/skillswap/repository/UserSkillRepository.java` & `SwapRequestRepository.java`
  ```java
  @Query("""
          SELECT sr FROM SwapRequest sr
          JOIN FETCH sr.requester
          JOIN FETCH sr.receiver
          JOIN FETCH sr.offeredSkill
          JOIN FETCH sr.requestedSkill
          WHERE sr.requester.id = :userId OR sr.receiver.id = :userId
          ORDER BY sr.createdAt DESC
          """)
  List<SwapRequest> findAllForUserWithDetails(@Param("userId") Long userId);
  ```

### 5.4 `@Transactional` & ACID Guarantees
- **What it is & Why it matters:** Submitting a review involves two writes: (1) inserting the `Review` row, and (2) recalculating and updating the reviewee's `avg_rating` and `review_count` on `users`. Without `@Transactional`, a failure between step 1 and step 2 leaves the database inconsistent. `@Transactional` wraps both operations in one database transaction: either both commit, or both roll back.
- **Surrounding Concepts:**
  - **ACID:** *Atomicity* (all-or-nothing), *Consistency* (constraints preserved), *Isolation* (concurrent transactions don't corrupt each other), *Durability* (committed data survives crashes).
  - **Spring Proxy Self-Invocation Pitfall:** `@Transactional` works via Spring AOP proxies; calling another `@Transactional` method on `this` bypasses the proxy and skips the transaction boundary.
  - **Rollback Rules:** By default, Spring rolls back on unchecked (`RuntimeException` / `Error`) exceptions, not checked exceptions.
  - **`@Transactional(readOnly = true)`:** Hint allowing Hibernate to skip dirty-checking snapshots on read-only queries, improving throughput and memory use.
- **Exact Code Reference:** `backend/src/main/java/com/skillswap/service/ReviewService.java` (paired with `RatingSummary.java` in `repository/projection/`)
  ```java
  @Transactional
  public ReviewResponse submitReview(String reviewerEmail, Long swapId, CreateReviewRequest request) {
      // ... validate participant, COMPLETED status, and no duplicate review ...
      User reviewee = isRequester ? swap.getReceiver() : swap.getRequester();
      Review saved = reviewRepository.saveAndFlush(
              new Review(swap, reviewer, reviewee, request.rating(), comment)
      );

      RatingSummary summary = reviewRepository.calculateRatingSummary(reviewee.getId());
      BigDecimal average = (summary == null || summary.average() == null)
              ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
              : BigDecimal.valueOf(summary.average()).setScale(2, RoundingMode.HALF_UP);
      int count = (summary == null || summary.count() == null) ? 0 : summary.count().intValue();
      reviewee.updateRating(average, count);

      return ReviewResponse.from(saved);
  }
  ```

### 5.5 State Machine Validation with Java 21 Switch Expressions
- **What it is & Why it matters:** A swap request cannot jump arbitrarily from `REJECTED` to `COMPLETED` or from `CANCELLED` to `ACCEPTED`. Modeling transitions explicitly with a Java 21 switch expression ensures invalid state changes are impossible at the domain level and fail fast with a `400 Bad Request`.
- **Surrounding Concepts:**
  - **Exhaustiveness Checking:** When switching over an enum (`SwapStatus`), the Java compiler guarantees every enum constant is handled — adding a new state immediately surfaces every switch that must be updated.
  - **Actor Authorization vs. Valid Transition:** Even when a transition is structurally valid (e.g., `PENDING` → `ACCEPTED`), only the **receiver** may accept/reject, only the **requester** may cancel while pending, and either participant may complete an accepted swap.
- **Exact Code Reference:** `backend/src/main/java/com/skillswap/entity/enums/SwapStatus.java`
  ```java
  public boolean canTransitionTo(SwapStatus next) {
      if (next == null) {
          return false;
      }
      return switch (this) {
          case PENDING -> next == ACCEPTED || next == REJECTED || next == CANCELLED;
          case ACCEPTED -> next == COMPLETED || next == CANCELLED;
          case REJECTED, COMPLETED, CANCELLED -> false;
      };
  }
  ```

### 5.6 Mutual Matching Algorithm (SQL Self-Join + Java Streams Scoring)
- **What it is & Why it matters:** Filtering in Java by loading *all* users into memory doesn't scale. SkillSwap splits matching into two optimal stages:
  1. **Database Layer (Filtering):** A JPQL/native SQL query with a text block (`"""`) joins `user_skills` using the composite index `(skill_id, type)` to return **only** candidates `B` where `B` *offers* a skill `A` *requests* **AND** `B` *requests* a skill `A` *offers* (excluding `A` themselves).
  2. **Service Layer (Ranking):** Java Streams group matched pairs per candidate, compute a weighted score:
     - **Exact mutual match base:** `+50`
     - **Reputation score:** `avg_rating × 10`
     - **Proficiency bonus (candidate's offered skill):** `EXPERT` (+30) > `INTERMEDIATE` (+20) > `BEGINNER` (+10)
     and sort descending.
- **Surrounding Concepts:**
  - **Set Intersection vs. Cross-Join:** Joining on matching `skill_id` and opposite `type` avoids quadratic comparisons in application code.
  - **Determinism & Tie-Breaking:** Adding a secondary comparator (e.g., `avgRating` or `userId`) guarantees stable ranking when scores tie.
- **Exact Code Reference:** `backend/src/main/java/com/skillswap/repository/UserSkillRepository.java` & `backend/src/main/java/com/skillswap/service/MatchingService.java`
  ```java
  // UserSkillRepository.java — indexed self-join returning typed MutualMatchRow records
  @Query("""
          SELECT new com.skillswap.repository.projection.MutualMatchRow(
              cand.id, cand.name, cand.bio, cand.avgRating, cand.reviewCount,
              candOffer.skill.id, candOffer.skill.name, candOffer.proficiency,
              candReq.skill.id, candReq.skill.name
          )
          FROM UserSkill myReq
          JOIN UserSkill candOffer
              ON candOffer.skill.id = myReq.skill.id
             AND candOffer.type = com.skillswap.entity.enums.SkillType.OFFERED
          JOIN candOffer.user cand
          JOIN UserSkill myOffer
              ON myOffer.user.id = myReq.user.id
             AND myOffer.type = com.skillswap.entity.enums.SkillType.OFFERED
          JOIN UserSkill candReq
              ON candReq.user.id = cand.id
             AND candReq.skill.id = myOffer.skill.id
             AND candReq.type = com.skillswap.entity.enums.SkillType.REQUESTED
          WHERE myReq.user.id = :currentUserId
            AND myReq.type = com.skillswap.entity.enums.SkillType.REQUESTED
            AND cand.id <> :currentUserId
            AND myReq.skill.id <> myOffer.skill.id
          """)
  List<MutualMatchRow> findMutualMatches(@Param("currentUserId") Long currentUserId);
  ```
  ```java
  // MatchingService.java — Java Streams deduplication & weighted ranking
  return rawRows.stream()
          .collect(Collectors.groupingBy(MutualMatchRow::candidateId))
          .values().stream()
          .map(this::buildBestMatchForCandidate)
          .sorted(Comparator
                  .comparingDouble(MatchResponse::score).reversed()
                  .thenComparing(MatchResponse::avgRating, Comparator.reverseOrder())
                  .thenComparing(MatchResponse::candidateName, String.CASE_INSENSITIVE_ORDER))
          .toList();
  ```

### 5.7 Global Exception Handling (`@RestControllerAdvice`)
- **What it is & Why it matters:** Rather than repeating `try/catch` blocks in every controller, a single `@RestControllerAdvice` class catches exceptions across all controllers and converts them into a uniform JSON `ErrorResponse(timestamp, status, error, message, path, validationErrors)` with proper HTTP status codes.
- **Surrounding Concepts:**
  - **HTTP Semantics:** `400` (bad input / invalid state transition), `401` (unauthenticated), `403` (forbidden action), `404` (not found), `409` (conflict/duplicate), `500` (unexpected server error with sanitized message).
  - **Security Note:** Filter-level authentication errors (before reaching a controller) are handled by `AuthenticationEntryPoint`, *not* `@RestControllerAdvice`.
- **Exact Code Reference:** `backend/src/main/java/com/skillswap/exception/GlobalExceptionHandler.java` & `ErrorResponse.java`
  ```java
  @RestControllerAdvice
  public class GlobalExceptionHandler {
      @ExceptionHandler(ResourceNotFoundException.class)
      public ResponseEntity<ErrorResponse> handleNotFound(
              ResourceNotFoundException ex,
              HttpServletRequest request
      ) {
          return build(HttpStatus.NOT_FOUND, ex.getMessage(), request);
      }

      @ExceptionHandler(MethodArgumentNotValidException.class)
      public ResponseEntity<ErrorResponse> handleValidation(
              MethodArgumentNotValidException ex,
              HttpServletRequest request
      ) {
          Map<String, String> fieldErrors = new LinkedHashMap<>();
          for (FieldError err : ex.getBindingResult().getFieldErrors()) {
              fieldErrors.putIfAbsent(err.getField(), err.getDefaultMessage());
          }
          ErrorResponse body = ErrorResponse.withValidation(
                  HttpStatus.BAD_REQUEST.value(),
                  HttpStatus.BAD_REQUEST.getReasonPhrase(),
                  "Validation failed for one or more fields.",
                  request.getRequestURI(),
                  fieldErrors
          );
          return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
      }
  }
  ```

### 5.8 Unit Testing with JUnit 5 & Mockito
- **What it is & Why it matters:** Fast, isolated unit tests verify core business logic (`MatchingService` scoring math and `SwapRequestService` state machine + authorization rules) without booting Spring or requiring a running MySQL server.
- **Surrounding Concepts:**
  - **Mocking vs. Stubbing:** `@Mock` creates test doubles for repositories; `@InjectMocks` injects them into the service under test; `when(...).thenReturn(...)` stubs data; `verify(...)` asserts interactions.
  - **Arrange–Act–Assert (AAA):** Keeps every test focused on one clear scenario (happy path, invalid transition, unauthorized actor, tie-breaking, empty matches).
  - **Why Complement With Integration Tests Later:** Unit tests verify service logic in milliseconds, while integration tests (`@DataJpaTest` / Testcontainers) verify SQL queries, indexes, and Hibernate mappings.
- **Exact Code Reference:** `backend/src/test/java/com/skillswap/service/MatchingServiceTest.java` & `backend/src/test/java/com/skillswap/service/SwapRequestServiceTest.java`
  ```java
  // SwapRequestServiceTest.java — parameterized check over invalid transitions
  @ParameterizedTest
  @CsvSource({
          "PENDING, COMPLETED",
          "REJECTED, ACCEPTED",
          "REJECTED, COMPLETED",
          "COMPLETED, CANCELLED",
          "COMPLETED, ACCEPTED",
          "CANCELLED, ACCEPTED",
          "ACCEPTED, PENDING"
  })
  void invalidStateTransitionsThrowException(SwapStatus current, SwapStatus next) {
      SwapRequest swap = swap(100L, alice, bob, current);
      when(userService.getUserEntityByEmail("bob@example.com")).thenReturn(bob);
      when(swapRequestRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(swap));

      assertThrows(InvalidStateTransitionException.class, () ->
              swapRequestService.transitionStatus("bob@example.com", 100L, next)
      );
  }
  ```

---

## 6. API Endpoint Reference

> Status: **All Backend Endpoints Live** — Interactive Swagger UI served at `/swagger-ui.html`.

| Phase | Method | Endpoint | Auth | Purpose | Key Status Codes |
|---|---|---|---|---|---|
| 1 | `POST` | `/api/auth/register` | Public | Register user & return JWT | `201`, `400`, `409` |
| 1 | `POST` | `/api/auth/login` | Public | Authenticate & return JWT | `200`, `400`, `401` |
| 1 | `GET` | `/api/users/me` | JWT | View current user profile | `200`, `401` |
| 1 | `PUT` | `/api/users/me` | JWT | Update name / bio | `200`, `400`, `401` |
| 1 | `GET` | `/api/users/{id}` | JWT | View public user profile | `200`, `401`, `404` |
| 2 | `GET` | `/api/skills` | JWT | List canonical skill catalog | `200`, `401` |
| 2 | `POST` | `/api/skills` | JWT | Add a canonical skill | `201`, `400`, `409` |
| 2 | `GET` | `/api/user-skills/me` | JWT | List my `OFFERED`/`REQUESTED` skills | `200`, `401` |
| 2 | `POST` | `/api/user-skills` | JWT | Add offered or requested skill | `201`, `400`, `404`, `409` |
| 2 | `PUT` | `/api/user-skills/{id}` | JWT | Update proficiency level | `200`, `403`, `404` |
| 2 | `DELETE` | `/api/user-skills/{id}` | JWT | Remove a user skill | `204`, `403`, `404` |
| 2 | `GET` | `/api/matches` | JWT | Ranked mutual skill matches | `200`, `401` |
| 3 | `POST` | `/api/swaps` | JWT | Send a swap request | `201`, `400`, `404`, `409` |
| 3 | `GET` | `/api/swaps/me` | JWT | List sent & received swaps | `200`, `401` |
| 3 | `PATCH` | `/api/swaps/{id}/status` | JWT | Transition swap status | `200`, `400`, `403`, `404` |
| 3 | `POST` | `/api/swaps/{id}/sessions` | JWT | Schedule session for accepted swap | `201`, `400`, `403`, `404` |
| 3 | `GET` | `/api/swaps/{id}/sessions` | JWT | List sessions for a swap | `200`, `403`, `404` |
| 3 | `POST` | `/api/swaps/{id}/reviews` | JWT | Submit 1–5 star review & recalc `avg_rating` | `201`, `400`, `403`, `404`, `409` |
| 3 | `GET` | `/api/users/{id}/reviews` | JWT | List reviews received by user | `200`, `404` |

### Phase 1 Live JSON Examples

**`POST /api/auth/register` (`201 Created`)**
```json
// Request
{
  "name": "Alice",
  "email": "alice@example.com",
  "password": "password123",
  "bio": "Backend engineer trading Java for design."
}
```
```json
// Response
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "expiresInMs": 86400000,
  "user": {
    "id": 1,
    "name": "Alice",
    "email": "alice@example.com",
    "bio": "Backend engineer trading Java for design.",
    "avgRating": 0.00,
    "reviewCount": 0,
    "createdAt": "2026-12-30T08:00:00Z"
  }
}
```

**`PUT /api/users/me` (`200 OK`, `Authorization: Bearer <jwt>`)**
```json
// Request
{
  "name": "Alice Johnson",
  "bio": "Java 21 & Spring Boot mentor."
}
```

### Phase 2 Live JSON Examples

**`POST /api/user-skills` (`201 Created`, `Authorization: Bearer <jwt>`)**
```json
// Request
{
  "skillId": 10,
  "type": "OFFERED",
  "proficiency": "EXPERT"
}
```

**`GET /api/matches` (`200 OK`, `Authorization: Bearer <jwt>`)**
```json
[
  {
    "candidateId": 2,
    "candidateName": "Bob",
    "candidateBio": "Brand designer learning backend engineering.",
    "avgRating": 4.50,
    "reviewCount": 8,
    "score": 125.0,
    "scoreBreakdown": {
      "baseMatch": 50.0,
      "ratingBonus": 45.0,
      "proficiencyBonus": 30.0
    },
    "theyOfferSkillId": 20,
    "theyOfferSkillName": "Graphic Design",
    "theirProficiency": "EXPERT",
    "theyRequestSkillId": 10,
    "theyRequestSkillName": "Java",
    "matchedPairs": [
      {
        "theyOfferSkillId": 20,
        "theyOfferSkillName": "Graphic Design",
        "theirProficiency": "EXPERT",
        "theyRequestSkillId": 10,
        "theyRequestSkillName": "Java"
      }
    ]
  }
]
```

### Phase 3 Live JSON Examples

**`PATCH /api/swaps/10/status` (`200 OK`, `Authorization: Bearer <jwt>`)**
```json
// Request
{
  "status": "ACCEPTED"
}
```

**`POST /api/swaps/10/sessions` (`201 Created`, `Authorization: Bearer <jwt>`)**
```json
// Request
{
  "scheduledAt": "2027-01-15T14:00:00Z",
  "durationMinutes": 60,
  "meetingLink": "https://meet.google.com/abc-defg-hij",
  "notes": "Cover Spring Security filter chain & Figma basics."
}
```

**`POST /api/swaps/10/reviews` (`201 Created`, `Authorization: Bearer <jwt>`)**
```json
// Request
{
  "rating": 5,
  "comment": "Clear explanations and super punctual!"
}
```

---

## 7. Setup, Run & Testing Guide

### Prerequisites
- **Java 21+** (JDK 24.0.2 detected; Maven compiles with `--release 21`)
- **Maven 3.9.9** (installed at `C:\Users\chand\tools\apache-maven-3.9.9\bin\mvn.cmd`)
- **MySQL 8.0** running locally on port `3306`
- **Node.js 24+ & npm** (for Phase 4 frontend)

### 1. Database Setup (MySQL)
```sql
CREATE DATABASE IF NOT EXISTS skillswap_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

### 2. Backend (`backend/`)
Set environment variables (or configure in your IDE run config):
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/skillswap_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="replace-with-a-base64-or-long-random-secret-at-least-32-chars"

Set-Location "c:\chand\a_project\backend"
& "C:\Users\chand\tools\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
```

> **Tip:** Add `C:\Users\chand\tools\apache-maven-3.9.9\bin` to your Windows User `PATH` if you want to run `mvn` directly without the full path.

### 3. Swagger UI
Once running, open:
- `http://localhost:8080/swagger-ui.html`
- `http://localhost:8080/v3/api-docs`

### 4. Unit Tests (JUnit 5 + Mockito)
```powershell
Set-Location "c:\chand\a_project\backend"
& "C:\Users\chand\tools\apache-maven-3.9.9\bin\mvn.cmd" test
```

### 5. Frontend (`frontend/`)
```powershell
Set-Location "c:\chand\a_project\frontend"
npm install
npm run dev
```
Open `http://localhost:5173`. Vite automatically proxies `/api` requests to the Spring Boot backend running on `http://localhost:8080`.

To create a production bundle:
```powershell
Set-Location "c:\chand\a_project\frontend"
npm run build
```
