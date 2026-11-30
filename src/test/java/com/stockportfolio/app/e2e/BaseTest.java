package com.stockportfolio.app.e2e;

import com.microsoft.playwright.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.nio.file.Paths;

/**
 * Common setup for all E2E tests.
 * Spring starts the real app on port 8082 (with the test database),
 * and Playwright drives a real browser against it.
 *
 * Pick the browser with: mvn test -Dbrowser=firefox   (chromium / firefox / webkit)
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
public abstract class BaseTest {

    static final String BASE_URL = "http://localhost:8082";
    static final String PASSWORD = "secret123";
    static final String BROWSER = System.getProperty("browser", "chromium");

    static Playwright playwright;
    static Browser browser;
    static int userCounter = 0;

    BrowserContext context;
    Page page;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeAll
    static void startBrowser() throws Exception {
        FakeStockApi.start();
        playwright = Playwright.create();
        BrowserType type = switch (BROWSER) {
            case "firefox" -> playwright.firefox();
            case "webkit" -> playwright.webkit();
            default -> playwright.chromium();
        };
        browser = type.launch();
    }

    @AfterAll
    static void closeBrowser() {
        playwright.close();
    }

    @BeforeEach
    void openPage() {
        context = browser.newContext();
        page = context.newPage();
        page.setDefaultTimeout(5000);
        page.onDialog(Dialog::accept);   // accept "Are you sure?" popups
    }

    @AfterEach
    void closePage(TestInfo info) {
        String name = info.getTestClass().get().getSimpleName() + "_" + info.getDisplayName()
                .replaceAll("[^A-Za-z0-9_-]", "_");
        page.screenshot(new Page.ScreenshotOptions()
                .setPath(Paths.get("target/screenshots/" + BROWSER + "/" + name + ".png"))
                .setFullPage(true));
        context.close();
        FakeStockApi.setFailing(false);
    }

    // ---------- helpers ----------

    String newUsername() {
        userCounter++;
        return "user" + System.currentTimeMillis() % 100000 + "_" + userCounter;
    }

    void register(String username) {
        page.navigate(BASE_URL + "/auth/register");
        page.fill("#username", username);
        page.fill("#email", username + "@test.com");
        page.fill("#password", PASSWORD);
        page.click("button:has-text('Create Account')");
    }

    void login(String username) {
        page.navigate(BASE_URL + "/auth/login");
        page.fill("#username", username);
        page.fill("#password", PASSWORD);
        page.click("button:has-text('Login')");
    }

    /** Registers a fresh user and logs in. Returns the username. */
    String loginAsNewUser() {
        String username = newUsername();
        register(username);
        login(username);
        return username;
    }

    void makeAdmin(String username) {
        jdbc.update("UPDATE users SET role = 'ADMIN' WHERE username = ?", username);
    }

    /** Creates a portfolio and returns its id. */
    String createPortfolio(String name) {
        page.navigate(BASE_URL + "/portfolio");
        page.fill("#name", name);
        page.click("button:has-text('Create')");
        String href = page.locator(".card:has(h2:has-text('" + name + "')) a:has-text('View Holdings')")
                .getAttribute("href");
        return href.split("/")[2];
    }

    void openHoldings(String portfolioId) {
        page.navigate(BASE_URL + "/portfolio/" + portfolioId + "/holdings");
    }

    void buy(String symbol, String name, String quantity, String price) {
        page.fill("#buySymbol", symbol);
        page.fill("#buyName", name);
        page.fill("#buyQty", quantity);
        page.fill("#buyPrice", price);
        page.click("#buyBtn");
    }

    Locator holdingRows() {
        return page.locator(".card:has(h2:has-text('Current Holdings')) tr:has(td)");
    }

    Locator transactionRows() {
        return page.locator(".card:has(h2:has-text('Transaction History')) tr:has(td)");
    }

    /** Holdings of a portfolio as seen by its owner, checked through the database. */
    int countHoldingsInDb(String portfolioId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM holdings WHERE portfolio_id = ?",
                Integer.class, Long.parseLong(portfolioId));
    }
}
