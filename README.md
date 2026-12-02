# Java Interview Trainer

Practice Java theory questions before client interviews. Categories: **Java Core**, **Spring**, **Databases**.
100% Java stack: Spring Boot 3.3 + Vaadin Flow 24 + Hibernate (Spring Data JPA) + PostgreSQL/H2.

---

## Running

### Mobile (installable PWA)
The app can be installed from a mobile browser and opened in a standalone window.
Run it on a server with HTTPS (required by browsers for installation), then:

- **Android:** open the site in Chrome and choose **Install app** / **Add to Home screen**.
- **iPhone/iPad:** open the site in Safari, tap **Share**, then **Add to Home Screen**.

The mobile app uses the same server and account as the web app; an internet connection is
required to sign in, take tests, and save results. The admin interface is also available on
mobile, with a responsive layout.

### Dev (H2 in-memory, fastest)
```
mvn spring-boot:run
```
Open <http://localhost:8080>. H2 console: <http://localhost:8080/h2> (`jdbc:h2:mem:javatest`, user `sa`, no password).

### Production (PostgreSQL)
```
createdb javatest                       # or use any PG instance
mvn -Pproduction package
java -Dspring.profiles.active=prod -jar target/java-interview-trainer-1.0.0-SNAPSHOT.jar
```
Override DB creds with env vars: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`.

### Default accounts (seeded on first run)
| Email           | Password   | Roles                |
|-----------------|------------|----------------------|
| `admin@local`   | `admin123` | `ROLE_USER`, `ROLE_ADMIN` |

Change the admin password in `DataInitializer.seedAdmin()` before deploying.

### Authentication and authorization
The app supports email/password sign-in and role-based authorization (`ROLE_USER` and
`ROLE_ADMIN`). Google and GitHub sign-in are optional. **GitHub OAuth Apps are free and do not
require a paid trial or billing details.** To enable GitHub sign-in:

1. In GitHub, open **Settings → Developer settings → OAuth Apps → New OAuth App**.
2. Set the homepage URL to `http://localhost:8080` and the callback URL to
   `http://localhost:8080/login/oauth2/code/github`.
3. Create the app and copy its Client ID and generate a Client secret.
4. Set the credentials and email scope before starting the app (PowerShell):

   ```powershell
   $env:SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_CLIENT_ID = "your-client-id"
   $env:SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_CLIENT_SECRET = "your-client-secret"
   $env:SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GITHUB_SCOPE = "read:user,user:email"
   mvn spring-boot:run
   ```

GitHub sign-in requires a verified email on the GitHub account. The app requests the `user:email`
scope to retrieve it securely, including when the address is private. New OAuth users receive only
`ROLE_USER`; existing roles are preserved.

Google remains optional. To enable it, create a Web application OAuth client in Google Cloud
Console and register `http://localhost:8080/login/oauth2/code/google` as an authorized redirect
URI. Set `SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_CLIENT_ID`,
`SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_CLIENT_SECRET`, and
`SPRING_SECURITY_OAUTH2_CLIENT_REGISTRATION_GOOGLE_SCOPE=openid,profile,email`.

For IntelliJ, add the corresponding provider environment variables under **Run → Edit
Configurations → Application → Environment variables**, then restart the app. For production,
use the deployed HTTPS callback URL instead of localhost; create separate OAuth apps for local and
production environments if both callback URLs are needed. Never commit OAuth client secrets.

---

## Stack

| Layer       | Tech                                                  |
|-------------|-------------------------------------------------------|
| Language    | Java 21                                               |
| Backend     | Spring Boot 3.3, Spring Data JPA, Spring Security     |
| ORM         | Hibernate (JPA provider)                              |
| Frontend    | Vaadin Flow 24 (UI written 100% in Java)              |
| DB (dev)    | H2 in-memory                                          |
| DB (prod)   | PostgreSQL                                            |
| Build       | Maven                                                 |

---

## Database schema

```
┌──────────────┐        ┌────────────┐
│    users     │N      N│   roles    │
│  id (PK)     ├────────┤  id (PK)   │
│  email (UQ)  │ via    │  name (UQ) │
│  password_hash│ user_roles         │
│  display_name│        └────────────┘
│  created_at  │
└──────┬───────┘
       │1
       │
       │N
┌──────┴────────────────┐
│   test_results        │
│  id, user_id, started_at, finished_at,
│  total_questions, correct_count
└──────┬────────────────┘
       │1
       │N
┌──────┴───────────────────┐    ┌──────────────────┐
│  test_result_details     │N  1│    questions     │1     N┌─────────────────┐
│  id, test_result_id,     ├────┤ id, text,        ├───────┤ answer_options  │
│  question_id,            │    │ code_snippet,    │       │ id, question_id,│
│  selected_option_id (n)  │    │ category, type,  │       │ text, correct,  │
│  correct (bool),         │    │ explanation      │       │ position        │
│  category (denorm)       │    └──────────────────┘       └─────────────────┘
└──────────────────────────┘
```

- `users` ↔ `roles`: many-to-many via `user_roles`.
- `users` 1 ─ N `test_results`.
- `test_results` 1 ─ N `test_result_details`.
- `questions` 1 ─ N `answer_options`. `Question.options` is owning side; cascade `ALL` + `orphanRemoval=true`.
- `test_result_details.category` is **denormalized** so per-category stats are one SQL `GROUP BY`. Snapshot — survives later question recategorization.

---

## Package layout

```
com.javatest.app
├── Application.java                  Spring Boot entry + @Theme("javatest")
├── entities/                         JPA @Entity classes + enums (Category, QuestionType)
├── repositories/                     Spring Data JPA repos (extends JpaRepository)
├── services/                         Business logic (transactional)
│   ├── UserService                   register, lookup
│   ├── QuestionService               random batch, CRUD for admin
│   ├── TestService                   finishAndSave, loadFull
│   ├── StatisticsService             overall + per-category + history aggregates
│   └── TestSession                   @VaadinSessionScope mutable test state
├── security/
│   ├── SecurityConfig                extends VaadinWebSecurity (form login)
│   ├── DatabaseUserDetailsService    loads users from users table
│   └── SecurityUtils                 current-user helpers for UI thread
├── ui/                               Vaadin views
│   ├── MainLayout                    AppLayout (drawer + header)
│   ├── LoginView                     @AnonymousAllowed
│   ├── RegisterView                  @AnonymousAllowed
│   ├── DashboardView                 @PermitAll, route ""
│   ├── TestSetupView                 category picker + count
│   ├── TestTakingView                sequential question screen
│   ├── TestResultView                summary with per-question breakdown
│   └── admin/                        @RolesAllowed("ROLE_ADMIN")
│       ├── AdminQuestionListView
│       └── AdminQuestionEditView
└── config/
    └── DataInitializer               seeds roles, admin, starter questions
```

---

## Navigation flow

```
Unauthenticated  →  /login  (or /register → /login)
                       │
                       ▼ Spring Security form login (POST /login)
                       │
Authenticated    →  /          (DashboardView)
                    ├── /test/setup    pick categories + count
                    │       └── /test           one question per screen
                    │               └── /test/result/{id}   summary
                    └── /admin/questions       (ADMIN only)
                            └── /admin/questions/edit/{id?}
```

---

## Services overview (no REST layer — Vaadin calls services directly)

| Service              | Used by                                | Notes                                                                 |
|----------------------|----------------------------------------|-----------------------------------------------------------------------|
| `UserService`        | RegisterView, security layer           | BCrypt hashing, role assignment                                       |
| `QuestionService`    | TestSetupView, Admin views             | `pickRandomBatch` uses native `ORDER BY RANDOM() LIMIT n`             |
| `TestSession`        | TestSetupView, TestTakingView, ResultView | Vaadin-session-scoped, holds active test state in memory          |
| `TestService`        | TestTakingView (finish)                | One transaction persists `TestResult` + N `TestResultDetail` rows     |
| `StatisticsService`  | DashboardView                          | Aggregate queries — no per-row pulls                                  |

---

## Markdown questions

Question text, answer options and explanations are stored as **Markdown** (rendered by
`commonmark-java` → `MarkdownArea`). Authors don't type syntax by hand — each prose field is a
[MarkdownEditor](src/main/java/com/javatest/app/ui/component/MarkdownEditor.java) with a
**format toolbar that appears on focus**:

- **B** bold, *I* italic, ~~S~~ strikethrough, **H** heading
- `</>` inline code, **highlight** (`<mark>`), bullet / numbered lists, table, quote, link

The toolbar buttons wrap/insert Markdown at the caret; the stored value stays plain Markdown, so
nothing downstream changes. Code blocks are syntax-highlighted client-side by **highlight.js**.

The **code snippet** lives in its own plain box (not the toolbar editor) and is appended to the
question as a ```java fence — so the original questions render (now highlighted) without migration.
The admin editor ([AdminQuestionEditView](src/main/java/com/javatest/app/ui/admin/AdminQuestionEditView.java))
shows a **live preview** beside the form, updated as you type or click toolbar buttons.

> Dev gotcha: Vaadin serves the theme at a non-hashed URL (`/VAADIN/themes/javatest/styles.css`),
> so after editing `styles.css` your browser may show a **cached** copy. Hard-refresh (Ctrl+F5) to
> pick up theme changes. First-time end users are unaffected.

> highlight.js is loaded from a CDN on `MainLayout`. For an offline deployment, vendor
> `highlight.min.js` + a theme CSS into `src/main/frontend/` and swap the `@JavaScript`/`@StyleSheet`
> annotations for local paths.

> Security: raw HTML in Markdown is passed through (so `<mark>` works). Question content is
> ADMIN-authored only. If untrusted users ever author questions, add a Jsoup allow-list
> sanitizer in `MarkdownArea.toHtml`.

## Single vs multiple-answer questions

Each question carries a `multiSelect` flag ([Question.java](src/main/java/com/javatest/app/entities/Question.java)):

- **Single** (default) — exactly one correct option; clicking an option locks the answer instantly.
- **Multiple** — "select all that apply"; the user toggles options and presses **Confirm answer**.
  An answer is correct only when the chosen set **exactly equals** the correct set
  (computed in [TestService](src/main/java/com/javatest/app/services/TestService.java) — the same
  set-equality rule covers both modes).

The test screen shows a chip — **Select one answer** / **Select all that apply** — *before* the user
answers, so the mode is never ambiguous. The post-test review marks each option:
✓ correct & chosen, ○ correct but **missed** (dashed green), ✗ wrong & chosen.

The mode is **derived automatically**: in the admin editor, tick **more than one** option as
correct and the question becomes "select all that apply" — there's no separate toggle. The
pre-confirm "selected" highlight is neutral charcoal (deliberately not red/green, so it never
reads as right/wrong before you confirm).

## Format toolbar

Prose fields (question, options, explanation) use [MarkdownEditor](src/main/java/com/javatest/app/ui/component/MarkdownEditor.java):
a format toolbar appears on focus (bold, italic, strikethrough, heading, inline code, highlight,
link, bullet/numbered lists, quote, table). It writes Markdown for the user. Pressing **Enter**
inside a list or quote continues it; an empty item exits. The code snippet stays in its own plain box.

## Dev gotchas (learned the hard way)

- **Stale theme CSS.** Vaadin serves the theme at a non-hashed URL (`/VAADIN/themes/javatest/styles.css`),
  so browsers cache it aggressively. After editing `styles.css`, **hard-refresh (Ctrl+F5)** — otherwise you
  see the old styles. Building with `mvn clean ...` regenerates the bundle server-side.
- **Leftover server on port 8080.** If a previous `spring-boot:run` / `java -jar` is still alive, a new run
  fails with *"Port 8080 was already in use"* and you keep hitting the **old** code. Kill it first
  (Windows: `Get-NetTCPConnection -LocalPort 8080 | %{ Stop-Process -Id $_.OwningProcess -Force }`).

## Extending

- **Add a category** → enum value in `Category.java` (no schema change; stored as STRING).
- **Add a question type** → enum value in `QuestionType.java` + UI branch in `TestTakingView` and `AdminQuestionEditView`.
- **Import JSON** → drop a `questions.json` in `src/main/resources` and read it from a new branch in `DataInitializer.seedQuestions()`. Suggested shape: `[{ "text":"…", "code":"…", "category":"JAVA_CORE", "type":"CODE_OUTPUT", "explanation":"…", "options":[{"text":"…","correct":true},…] }]`. Use `ObjectMapper` (already on the classpath via spring-boot-starter-json).
- **More feedback** → wire a "Skip" button in `TestTakingView` (selection stays null → recorded as incorrect).
- **Timed tests** → add `Duration timeLimit` to `TestSession`, push remaining seconds via `UI.access` from a `ScheduledExecutorService`.

---

## Notes

- `spring.jpa.hibernate.ddl-auto=update` keeps the schema in sync during dev. For prod, switch to Flyway/Liquibase migrations.
- `spring.jpa.open-in-view=false` — OSIV off, so services explicitly initialise lazy collections before returning to the UI (see `QuestionService.pickRandomBatch`).
- Lumo CSS variables and utility classes (`LumoUtility.*`) provide the base look; `styles.css` overrides the option buttons and code block.
