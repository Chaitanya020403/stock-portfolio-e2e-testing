# CSE731 Software Testing — Final Project Test Plan

**Application under test:** Stock Portfolio Manager (Spring Boot 3.2 · Thymeleaf · MySQL 8 · Finnhub API)

| Team member | Roll No. |
|---|---|
| Chaitanya Nemade | MT2025032 |
| Parag Piprewar | MT2025083 |

**Status:** Completed
**Last updated:** 2026-11-30

---

## 1. Objective

Do end-to-end functional testing of a full-stack web application (web UI + application server + database), as the CSE731 final project brief requires. Every group of test cases is designed with a technique from the course syllabus, so each test can be traced back to a course topic.

### 1.1 How the plan covers the brief

| Requirement from the project brief | How this plan addresses it |
|---|---|
| Web app with UI, server code and a database | Spring MVC + Thymeleaf UI, Spring Boot server, MySQL database |
| E2E workflows with registration / authentication | Register → Login → Logout flows; JWT cookie authentication |
| Adding/editing records that update the DB | Create/delete portfolio, buy/sell holdings, transaction history |
| Critical workflow across the application | Register → Login → Create portfolio → Buy → View P&L → Sell → History |
| Client-side technique (bypass **or** session-data) | **Bypass testing** (main technique) + user-session data tests (extra) |
| Negative/edge cases: network failures, unauthorized access, form validation | Covered in sections 4.4, 4.5 and 4.6 |
| Playwright / Selenium / Cypress (+ Postman if needed) | **Playwright**. Its `request` API does what Postman would do. |
| No AI agents / agentic frameworks for testing | Plain scripted Playwright tests, no AI-driven test tools |
| Report: architecture, problems considered, tool choice, browser compatibility | Section 8 (report outline) |
| Report: test cases, bug reports, pass/fail summary | Sections 4, 6, 7 |
| Report: repository link with app, dependencies and tests | GitHub repository (Section 8) |

---

## 2. Application Overview

### 2.1 Features under test
- User registration and login (JWT stored in an HTTP-only cookie)
- Create, view and delete portfolios
- Buy stocks (add holdings) and sell stocks (remove holdings)
- Live price lookup and profit/loss calculation (Finnhub API)
- Transaction history for each portfolio
- Admin dashboard (users, portfolios, transactions)
- Role-based access control (USER / ADMIN)

### 2.2 Architecture (diagram to go in the report)

```
 Browser (Thymeleaf HTML + JS)
        │  HTTP (JWT cookie)
        ▼
 Spring Boot app :8081
   ├─ Security filter (JwtAuthFilter, role checks)
   ├─ Controllers  (Auth, Portfolio, Holding, Market, Admin)
   ├─ Services     (Auth, Portfolio, Holding, Market)
   └─ Repositories (Spring Data JPA)
        │                         │
        ▼                         ▼
   MySQL 8                 Finnhub REST API
   (users, portfolios,     (live stock quotes)
    holdings, transactions)
```

---

## 3. Test Strategy

### 3.1 Approach: test → report bugs → fix → re-test

We will **not** fix known bugs before testing. Instead:

1. Design test cases from the **expected behaviour** (the specification), not from what the app currently does.
2. **Run 1** on the original app (`v1-baseline`) → failing tests become bug reports.
3. Fix each bug in its own commit, referencing its bug ID.
4. **Run 2** on the fixed app (`v2-fixed`) → regression run showing the fixes work.
5. The report presents a before/after pass-rate comparison.

This shows that the tests actually find defects and that the fixes are verified.

### 3.2 Tool choice: Playwright (Java) + JUnit 5

| Need | Playwright feature |
|---|---|
| Cross-browser testing | Chromium and Firefox from a single test suite |
| Bypass testing (skipping client-side checks) | `request` API sends raw HTTP requests (Postman-like) |
| Session-data testing | Direct cookie / storage-state manipulation |
| Network failure simulation | Offline mode, route interception, plus a stub API server |
| Evidence for bug reports | Full-page screenshot after every test; JUnit XML reports |

### 3.3 Test environment
- **Separate test database** `stockportfolio_test` (Spring profile `test`), reset before every run so runs are repeatable.
- **Stub Finnhub server**: a small local mock returning fixed prices (e.g. AAPL = $150.00), so P&L checks are exact and failures can be triggered on demand. The real Finnhub API gives non-deterministic prices.
- **Browsers:** Chromium 159 and Firefox 159 (Playwright-bundled versions).
- **OS:** Ubuntu 24.04; Java 21; Maven; MySQL 8.
- Tests live in `src/test/java` and run with `mvn test`. The test starts the app itself on port 8082.

---

## 4. Test Design (by Syllabus Technique)

Target: **~30 test cases**, kept small so the presentation stays short.

### 4.1 Graph coverage — finite state machine of the web app
- Model pages/states: `LoggedOut`, `Login`, `Register`, `Portfolios`, `Holdings`, `Market`, `Admin`.
- Edges = user actions (login, logout, navigate, buy, sell, create, delete).
- **Criteria:** node coverage, edge coverage, and prime-path coverage for the critical workflow.
- **~8 tests**, including the full end-to-end critical workflow.

### 4.2 Input space partitioning — form inputs
- Input domain models for the **Register** form (username, email, password) and the **Buy** form (symbol, name, quantity, price).
- Characteristics: empty / valid / too short / too long / boundary (e.g. qty = −1, 0, 1, very large; symbol length 10 vs 11).
- **Criterion:** Base Choice Coverage (BCC).
- **~10 tests.**

### 4.3 Logic coverage — predicates
- **P1 (client-side):** Buy button enabled ⇔ `symbol ≠ "" ∧ name ≠ "" ∧ qty > 0 ∧ price > 0`
- **P2 (server-side):** access granted ⇔ `authenticated ∧ (ownsPortfolio ∨ isAdmin-route-allowed)`
- **Criterion:** Correlated Active Clause Coverage (CACC).
- **~6 tests.**

### 4.4 Bypass testing — client-side technique (main technique required by the brief)
Raw HTTP requests that skip the browser's validation:

| Level | Examples |
|---|---|
| Value-level | quantity = −5 / 0, price = 0, invalid email, 1-char password, 11-char symbol |
| Parameter-level | missing fields, extra fields, another user's `holdingId` / `portfolioId` |
| Control-flow-level | direct URL access without login, back button after logout, POST without the form page |

**~8 tests.**

### 4.5 User-session data based testing
- No cookie, tampered JWT, expired JWT, reusing the JWT cookie after logout.
- **~4 tests.**

### 4.6 Network failure handling
- Stub price API returns error / times out / unknown symbol → app must degrade gracefully.
- Browser offline mode during form submission.
- **~3 tests.**

### 4.7 Non-functional (overview)
- Cross-browser compatibility: the whole suite runs on Chromium and Firefox; results reported per browser.

### 4.8 Out of scope (with reason)
- **Mutation testing, symbolic/concolic testing:** suited to unit-level testing, not end-to-end web UI testing.
- **Performance / load testing:** beyond the functional scope of the brief.

---

## 5. Known Defects (found during exploratory testing, before formal tests)

Formal test cases are expected to catch these and possibly more.

| ID | Defect | Severity |
|---|---|---|
| BUG-01 | `/admin` dashboard has no controller, so even admins get 403 | High |
| BUG-02 | A user can sell another user's holding (IDOR: holding ownership not checked) | Critical |
| BUG-03 | Deleting a portfolio that has transactions fails (foreign key error) | High |
| BUG-04 | All errors (validation, not found, DB error, not logged in) show as a bare 403 | Medium |
| BUG-05 | Sell always removes the whole holding and records the buy price, not the market price | Medium |
| BUG-06 | Non-existent stock symbols can be bought; price shows as $0 | Low |
| BUG-07 | JWT cookie stays valid after logout | High |
| BUG-08 | Symbol longer than 10 chars crashes on DB insert | Low |

All 8 were confirmed by the tests in Run 1 and fixed (see the report for details).

---

## 6. Bug Report Template

| Field | Content |
|---|---|
| Bug ID | BUG-xx |
| Title | One-line summary |
| Found by test | TC-xx |
| Severity | Critical / High / Medium / Low |
| Browser(s) | Chromium / Firefox |
| Steps to reproduce | Numbered steps |
| Expected result | Per specification |
| Actual result | Observed behaviour |
| Evidence | Screenshot / trace file |
| Status | Open / Fixed in commit `<sha>` / Verified in Run 2 |

---

## 7. Test Execution Summary

| Run | App version | Browser | Total | Passed | Failed | Pass rate |
|---|---|---|---|---|---|---|
| Run 1 | v1-baseline | Chromium | 41 | 28 | 13 | 68.3% |
| Run 1 | v1-baseline | Firefox | 41 | 28 | 13 | 68.3% |
| Run 2 | v2-fixed | Chromium | 41 | 41 | 0 | 100% |
| Run 2 | v2-fixed | Firefox | 41 | 41 | 0 | 100% |

---

## 8. Deliverables

- [x] **Report PDF**: `docs/report/MT2025032_MT2025083.pdf`, containing:
  - [x] Application architecture diagram
  - [x] Testing problems considered and techniques used (Section 4)
  - [x] Tool choice and justification (Section 3.2)
  - [x] Browser compatibility details
  - [x] List of test cases (ID, technique, description, expected result)
  - [x] Bug reports
  - [x] Execution summary with pass/fail rates (Run 1 vs Run 2)
  - [x] Repository link
- [ ] **GitHub repository**: push to GitHub (local commits are ready)
- [x] **Presentation slides** (9 slides): `docs/report/MT2025032_MT2025083_slides.pdf`

---

## 9. Work Split

| Area | Owner |
|---|---|
| FSM / workflow tests (4.1), admin tests, cross-browser runs, bug fixes | Chaitanya |
| Input space partitioning (4.2), logic coverage (4.3), bypass (4.4), session (4.5), network (4.6) | Parag |
| Test case list, bug reports, report, slides | Both |

---

## 10. Task Tracker

### Phase 0 — Baseline and setup
- [x] Get professor's approval of this plan
- [x] Commit DevOps/JUnit cleanup; tag `v1-baseline`
- [ ] Add Parag as a collaborator on the GitHub repo (later)
- [x] Add `test` Spring profile + `stockportfolio_test` database + reset script
- [x] Build stub Finnhub server (fixed prices, failure modes)
- [x] Add Playwright for Java to `pom.xml` (screenshots on every test)

### Phase 1 — Test design
- [x] Draw FSM diagram; derive edge / prime-path test paths
- [x] Input domain model tables for Register and Buy forms (BCC)
- [x] Truth tables for P1 and P2 (CACC)
- [x] Bypass matrix (value / parameter / control-flow)
- [x] Session and network-failure cases
- [x] Final test case list with IDs (TC-01 …)

### Phase 2 — Implement tests
- [x] Shared helpers in `BaseTest` (register, login, create portfolio, buy)
- [x] FSM / workflow tests
- [x] ISP tests
- [x] Logic coverage tests
- [x] Bypass tests
- [x] Session tests
- [x] Network failure tests

### Phase 3 — Run 1 (baseline)
- [x] Execute on Chromium and Firefox; save JUnit reports and screenshots
- [x] Write bug reports for every failure

### Phase 4 — Fix bugs
- [x] One commit per bug (`fix(BUG-xx): …`)
- [x] Tag `v2-fixed`

### Phase 5 — Run 2 (regression)
- [x] Execute on Chromium and Firefox; save JUnit reports and screenshots
- [x] Fill Section 7 summary; before/after comparison

### Phase 6 — Report and presentation
- [x] Report PDF
- [x] Slides
- [x] Final README update (how to run app + tests)

---

## 11. Open Questions

- [x] Professor's feedback on this approach: approved
- [x] Deadline: 2026-11-30, so keep the scope to ~30 tests
- [x] Playwright language: Java
