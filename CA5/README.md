# ScreenLog · Software Testing CA5

ScreenLog is a small movie and TV show watchlist application. The [report (PDF)](Report.pdf) and [Markdown source](DOC/Report.md) cover the architecture findings, fixes and test results. Run the commands below from `CA5/`.

The main application is a **single Spring Boot project**: Spring MVC handles HTTP requests, Thymeleaf renders the HTML pages, and browser-side JavaScript supports client-side behavior. A standalone React login form is included only as a fixture for React Testing Library and Snapshot Testing; it is not part of the actual page flow.

All application data is stored in Java collections in memory. There is **no database, JPA, Docker, or external movie API dependency**. Users and watchlist entries disappear when the application is restarted.

## Requirements

- JDK 21 or newer
- Node.js 22, 24 or 26+ and npm (tested with Node.js 24)
- Internet access on the first run to download Maven, npm packages and the Cypress binary
- A modern browser for manual checks. Cypress uses its bundled Electron browser by default.

Use the included Maven Wrapper. From `CA5/`, check the active runtimes with `./mvnw -v` (Windows `.\mvnw.cmd -v`) and `node -v`. The verified setup uses JDK 23 and Node 24.

### Selecting runtimes on macOS

If Maven finds JDK 17, select an installed JDK 21 or newer in the terminal running Maven.

```bash
export JAVA_HOME="$(/usr/libexec/java_home -v '21+')"
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw -v
```

If `node -v` reports Node 23, select Node 24 in the terminal running npm. With nvm, run `nvm install 24` once and `nvm use 24` in each new terminal. With Homebrew's `node@24` installed, use `export PATH="$(brew --prefix node@24)/bin:$PATH"`. Check `node -v` again before installing packages.

## Run the application

Open a terminal in the project root.

**Windows (CMD or PowerShell):**

```powershell
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**

```bash
./mvnw spring-boot:run
```

Open <http://localhost:8080>. The root path redirects to `/catalog`. To stop the application, press `Ctrl+C` in the terminal running Spring Boot.

## Architecture Testing (Java / ArchUnit)

Run the architecture tests from the project root:

**Windows:**
```cmd
.\mvnw.cmd test
```

**macOS / Linux:**
```bash
./mvnw test
```

The four ArchUnit rules cover layer dependencies, repository names, controller placement and service field injection. After renaming or moving Java classes, run `./mvnw clean test` to remove stale bytecode. The rules run under JUnit 5 in:

```text
src/test/java/com/example/screenlog/architecture/ArchitectureTest.java
```

## JavaScript and React tests

Install the locked dependencies from `CA5/` with `npm ci` for a clean checkout. The assignment's installation command also works.

```bash
npm install
```

Run all 39 Jest tests, including the snapshot. Use the second command to print coverage and require an existing snapshot.

```bash
npm test
npm test -- --ci --coverage --coverageReporters=text
```

Run only the plain JavaScript unit tests:

```bash
npm run test:unit
```

Run React Testing Library and Snapshot tests:

```bash
npm run test:react
```

The 33 unit tests cover registration and the title API with an injected fetch mock. The six React tests exercise `js/react/LoginForm.jsx`. Review changes to the rendered form before regenerating its [Jest snapshot](js-tests/react/__snapshots__/LoginForm.snapshot.test.jsx.snap) with `npm run test:react -- -u`.

## Cypress E2E test

1. Start the Spring Boot application in a first terminal using the command in the Run section.
2. Keep that terminal running.
3. Open a second terminal, change to the project root, and run:

```bash
npm run test:e2e
```

To open Cypress interactively:

```bash
npm run test:e2e:open
```

Cypress expects the application at `http://localhost:8080`. The [E2E spec](cypress/e2e/screenlog.cy.js) runs two scenarios.

1. A new user signs up and logs back in. The test compares visible Quick View fields with the real API response and checks that the saved watch status survives a reload and a new session.
2. One Quick View request returns a simulated HTTP 500. The next request goes to Spring Boot. The test checks that the error disappears and the film details become visible.

If Cypress reports a missing binary, run `npx cypress install` and `npx cypress verify` after installing the npm dependencies. If the terminal sets `ELECTRON_RUN_AS_NODE`, run `env -u ELECTRON_RUN_AS_NODE npm run test:e2e` on macOS or Linux to clear it for that command.

## Application workflow

1. Open `/register` and create an account.
2. Browse or search the catalog.
3. Use **Quick view** to load title details asynchronously from `/api/titles/{id}`.
4. Add titles to **My watchlist**.
5. Change a title's status (Plan to watch / Watching / Completed / Dropped).
6. Log out and log back in.

The catalog is seeded with fourteen sample titles (ten movies and four TV shows). No external movie service is called.

## Project structure

```text
src/main/java/com/example/screenlog/
  domain/model/       Domain records and enums
  repository/         Repository interfaces + in-memory implementations
  service/            Authentication, catalog, and watchlist logic
  web/controller/     Thymeleaf MVC controllers and API controllers

src/main/resources/
  templates/          Thymeleaf pages
  static/css/         Application stylesheet
  static/js/          Browser-side JavaScript

js/react/
  LoginForm.jsx       Standalone React component for testing practice

js-tests/
  unit/               Jest unit tests
  react/              React component tests and Jest snapshot

cypress/
  e2e/                Main user journey and Quick View recovery
  support/            Cypress support file (keep this directory/file)

src/test/java/        JUnit and ArchUnit tests
```

## Notes

- This is an educational testing fixture, not a production-ready authentication system.
- Passwords are hashed with the JDK PBKDF2 implementation before being stored in memory.
- There is no password reset, email verification, full authorization framework, or persistent account store.
- Session state and all collections are local to the running application process.
- The browser page uses Thymeleaf, not React. React is kept separate so students can practice component and snapshot testing without adding a separate frontend build system to the main application.
