package com.stockportfolio.app.e2e;

import org.junit.jupiter.api.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Graph coverage: the app is modelled as a state machine
 * (LoggedOut, Register, Login, Portfolios, Holdings, Market, Admin).
 * These tests cover its edges and the main end-to-end path.
 */
class WorkflowTest extends BaseTest {

    @Test
    void TC01_registerThenLogin_opensPortfolioPage() {
        String user = newUsername();
        register(user);
        assertThat(page.locator(".alert-success")).containsText("Account created");

        login(user);
        assertThat(page).hasURL(BASE_URL + "/portfolio");
        assertThat(page.locator("h1")).hasText("My Portfolios");
    }

    @Test
    void TC02_criticalWorkflow_buyCheckPnlSell() {
        loginAsNewUser();
        String id = createPortfolio("Tech");
        openHoldings(id);

        // buy 10 AAPL at $100, fake market price is $150
        buy("AAPL", "Apple", "10", "100");
        assertThat(holdingRows()).hasCount(1);
        assertThat(holdingRows().first()).containsText("$1500.00");   // current value
        assertThat(holdingRows().first()).containsText("$500.00");    // profit

        // sell it
        holdingRows().first().locator("button:has-text('Sell')").click();
        assertThat(holdingRows()).hasCount(0);
        assertThat(transactionRows()).hasCount(2);
        assertThat(transactionRows().nth(0)).containsText("SELL");
        assertThat(transactionRows().nth(1)).containsText("BUY");
    }

    @Test
    void TC03_sell_isRecordedAtMarketPrice() {
        loginAsNewUser();
        openHoldings(createPortfolio("Tech"));
        buy("AAPL", "Apple", "10", "100");

        holdingRows().first().locator("button:has-text('Sell')").click();

        // market price is $150, so the SELL should be recorded at $150 (not the buy price)
        assertThat(transactionRows().nth(0)).containsText("SELL");
        assertThat(transactionRows().nth(0)).containsText("$150.00");
    }

    @Test
    void TC04_partialSell_keepsRemainingShares() {
        loginAsNewUser();
        openHoldings(createPortfolio("Tech"));
        buy("AAPL", "Apple", "10", "100");

        holdingRows().first().locator("input[name=quantity]").fill("4");
        holdingRows().first().locator("button:has-text('Sell')").click();

        assertThat(holdingRows()).hasCount(1);
        assertThat(holdingRows().first().locator("td").nth(2)).hasText("6");
    }

    @Test
    void TC05_navigation_portfoliosMarketHoldings() {
        loginAsNewUser();
        String id = createPortfolio("Tech");

        page.click("nav a:has-text('Market')");
        assertThat(page.locator("h1")).hasText("Market Price Lookup");
        page.fill("input[name=symbol]", "AAPL");
        page.click("button:has-text('Search')");
        assertThat(page.locator(".stat-card").first()).containsText("$150.0");

        page.click("nav a:has-text('Portfolios')");
        page.click("a:has-text('View Holdings')");
        assertThat(page).hasURL(BASE_URL + "/portfolio/" + id + "/holdings");
    }

    @Test
    void TC06_logout_thenProtectedPage_redirectsToLogin() {
        loginAsNewUser();
        page.click("nav a:has-text('Logout')");
        assertThat(page).hasURL(BASE_URL + "/auth/login");

        page.navigate(BASE_URL + "/portfolio");
        assertThat(page).hasURL(BASE_URL + "/auth/login");
    }

    @Test
    void TC07_deleteEmptyPortfolio() {
        loginAsNewUser();
        createPortfolio("Old");
        page.click(".card:has(h2:has-text('Old')) button:has-text('Delete')");

        assertThat(page.locator("h2:has-text('Old')")).hasCount(0);
    }

    @Test
    void TC08_deletePortfolioWithTransactions() {
        loginAsNewUser();
        openHoldings(createPortfolio("Busy"));
        buy("AAPL", "Apple", "5", "100");

        page.navigate(BASE_URL + "/portfolio");
        page.click(".card:has(h2:has-text('Busy')) button:has-text('Delete')");

        assertThat(page).hasURL(BASE_URL + "/portfolio");
        assertThat(page.locator("h2:has-text('Busy')")).hasCount(0);
    }
}
