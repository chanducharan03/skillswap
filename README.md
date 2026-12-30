# SkillSwap — Cashless Peer-to-Peer Skill Exchange

![CI](https://img.shields.io/badge/CI-GitHub_Actions-2088FF?logo=githubactions&logoColor=white)
![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.4.5-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-3.4-06B6D4?logo=tailwindcss&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)

**SkillSwap** is a full-stack web platform where users trade skills without money—for example, User A offers **Java** and requests **Graphic Design**, while User B offers **Graphic Design** and requests **Java**.

> For architecture diagrams, normalized database rationale, deep-dive concept explanations, exact code references, and the full API guide, see **[PROJECT_GUIDE.md](PROJECT_GUIDE.md)** and **[AGENTS.md](AGENTS.md)**.

---

## Key Features

- **Stateless JWT Auth & Profiles:** Register/login with BCrypt hashing, JJWT (`HS256`) authentication, editable bio, and live `avg_rating` / `review_count`.
- **Normalized Skill Management:** Single `user_skills` join table tracking `OFFERED` and `REQUESTED` skills with proficiency levels (`BEGINNER`, `INTERMEDIATE`, `EXPERT`) and composite index `(skill_id, type)`.
- **Mutual Skill Matching Algorithm:**
  - **Database layer:** Indexed JPQL self-join finding candidates who offer what you request **and** request what you offer.
  - **Service layer:** Java Streams deduplicating candidates and ranking by `50 (mutual match) + (avgRating × 10) + proficiencyBonus` (`EXPERT = 30`, `INTERMEDIATE = 20`, `BEGINNER = 10`).
- **Swap Workflow State Machine:** Exhaustive Java 21 `switch` expressions enforce valid transitions (`PENDING`, `ACCEPTED`, `REJECTED`, `COMPLETED`, `CANCELLED`) and strict participant authorization.
- **Session Scheduling & Atomic Reviews:** Schedule sessions for `ACCEPTED` swaps and submit 1–5 star reviews for `COMPLETED` swaps that atomically recalculate `avg_rating` inside a `@Transactional` boundary.
- **4-Page React + Tailwind SPA:** Auth, Profile & Skills, Match Explorer (with transparent score breakdown), and My Swaps & Sessions.

---

## Repository Structure

```text
.
├── .github/workflows/ci.yml   # GitHub Actions CI (Maven test + Vite build)
├── .gitignore                 # Excludes target/, node_modules/, dist/, .env*
├── AGENTS.md                  # Persistent engineering & documentation rules
├── PROJECT_GUIDE.md           # Living architecture, schema & concept guide
├── backend/                   # Spring Boot 3.4.5 REST API (Maven, Java 21)
│   └── .env.example           # Required backend env vars template
└── frontend/                  # React 19 + Tailwind CSS SPA (Vite)
    └── .env.example           # Optional frontend API base URL template
```

---

## Quick Start (Local Development)

### Prerequisites
- **Java 21+**
- **Maven 3.9+**
- **MySQL 8.0+**
- **Node.js 20+ & npm**

### 1. Create the MySQL Database
```sql
CREATE DATABASE IF NOT EXISTS skillswap_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

### 2. Run the Backend (`backend/`)
Copy the keys from [backend/.env.example](backend/.env.example) into your shell or IDE run configuration:
```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/skillswap_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="replace-with-a-base64-encoded-256-bit-secret"

cd backend
mvn spring-boot:run
```
- API base URL: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

### 3. Run the Frontend (`frontend/`)
```powershell
cd frontend
npm install
npm run dev
```
- App URL: `http://localhost:5173` *(Vite proxies `/api` to `http://localhost:8080`)*

---

## Testing & Verification

```powershell
# Backend unit tests (JUnit 5 + Mockito — 25 tests)
cd backend
mvn test

# Frontend production build
cd frontend
npm run build
```

---

## Production Deployment Notes

- **Backend:** Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (strong random Base64 key ≥ 256-bit), `CORS_ALLOWED_ORIGINS` (your deployed frontend domain), and consider switching `JPA_DDL_AUTO=validate` once migrations are in place.
- **Frontend:** Set `VITE_API_BASE_URL` to your deployed backend URL (e.g., `https://api.your-domain.com`) before running `npm run build`, and serve the generated `frontend/dist/` folder (Vercel, Netlify, Cloudflare Pages, Nginx, etc.).
- **Security:** Never commit `.env` files, database passwords, or JWT signing secrets.
