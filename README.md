# 📈 Stock Portfolio Manager

A full-stack Stock Portfolio Manager built with Java Spring Boot, integrated with Finnhub API for live stock prices.

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.2 |
| Security | Spring Security + JWT |
| Database | MySQL 8 |
| Frontend | Thymeleaf + HTML/CSS |
| Market Data | Finnhub API |

## ✨ Features
- User registration and login with JWT authentication
- Create and manage multiple stock portfolios
- Buy and sell stocks with live price tracking via Finnhub API
- Real-time profit and loss calculation per holding
- Complete transaction history for every portfolio
- Admin dashboard to monitor all users and activity
- Auto-refreshing stock prices every 60 seconds
- Role-based access control (User and Admin roles)

## ⚙️ Local Setup Instructions

### Prerequisites
- Java 21
- Maven 3.8+
- MySQL 8
- Finnhub API key (free at https://finnhub.io)

### Steps

**1. Clone the repository**
```bash
git clone https://github.com/Chaitanya020403/stock-portfolio-e2e-testing.git
cd stock-portfolio-e2e-testing
```

**2. Create MySQL database**
```sql
CREATE DATABASE stockportfolio;
CREATE USER 'stockuser'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON stockportfolio.* TO 'stockuser'@'localhost';
FLUSH PRIVILEGES;
```

**3. Set up environment variables**
```bash
cp .env.example .env
nano .env
```
Fill in your actual values in the `.env` file. The app loads `.env` from the project root automatically on startup.

**4. Run the application**
```bash
mvn spring-boot:run
```

**5. Open in browser**
http://localhost:8081/auth/register

**6. Create admin account (optional)**

After registering, run this in MySQL:
```sql
UPDATE users SET role = 'ADMIN' WHERE username = 'your_username';
```
Then visit `http://localhost:8081/admin`

## 📁 Project Structure
stock-portfolio-manager/
├── src/
│   ├── main/
│   │   ├── java/com/stockportfolio/app/
│   │   │   ├── config/          # Security + App config
│   │   │   ├── controller/      # Auth, Portfolio, Holdings, Market, Admin
│   │   │   ├── dto/             # Request/Response objects
│   │   │   ├── entity/          # User, Portfolio, Holding, Transaction
│   │   │   ├── repository/      # JPA database interfaces
│   │   │   ├── security/        # JWT filter + utility
│   │   │   └── service/         # Business logic
│   │   └── resources/
│   │       ├── templates/       # Thymeleaf HTML pages
│   │       ├── static/css/      # Stylesheet
│   │       ├── application.properties
│   │       └── logback-spring.xml
│   └── test/                    # Playwright E2E tests (e2e/) + test settings
├── docs/                        # Test plan and project report
├── test-results/                # Results of test run 1 and run 2
├── run-tests.sh                 # Runs all tests on Chromium and Firefox
├── .env.example                 # Environment variable template
├── .gitignore
└── pom.xml

## 🧪 Running the E2E Tests

The tests use Playwright for Java and JUnit 5. They start the app on port 8082 with a separate
test database and a fake stock price server, so your normal data is not touched.

**1. Create the test database (once, as MySQL root)**
```sql
CREATE DATABASE stockportfolio_test;
GRANT ALL PRIVILEGES ON stockportfolio_test.* TO 'stockuser'@'localhost';
```

**2. Install the browsers (once)**
```bash
mvn exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.classpathScope=test -Dexec.args="install chromium firefox"
```

**3. Run the tests**
```bash
mvn test -Dbrowser=chromium      # or -Dbrowser=firefox
./run-tests.sh run2              # both browsers, saves results and prints a summary
```

Git tags: `v1-baseline` is the original app (13 tests fail, showing the bugs), `v2-fixed` has all bugs fixed (all tests pass).

## 🔒 Security Notes
- Passwords encrypted with BCrypt
- JWT tokens stored in HTTP-only cookies
- Sensitive credentials stored in `.env` file (never committed to Git)
- `.env` is listed in `.gitignore` — safe from accidental exposure

## 📊 API Endpoints
| Method | Endpoint | Description | Access |
|---|---|---|---|
| POST | `/auth/register` | Register new user | Public |
| POST | `/auth/login` | Login and get JWT | Public |
| GET | `/portfolio` | View all portfolios | User |
| POST | `/portfolio/create` | Create portfolio | User |
| GET | `/portfolio/{id}/holdings` | View holdings + P&L | User |
| POST | `/portfolio/{id}/holdings/add` | Buy a stock | User |
| POST | `/portfolio/{id}/holdings/remove/{hid}` | Sell a stock | User |
| GET | `/market/search?symbol=AAPL` | Live stock price | User |
| GET | `/admin` | Admin dashboard | Admin only |
