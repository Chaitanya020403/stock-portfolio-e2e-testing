package com.stockportfolio.app.e2e;

import org.junit.jupiter.api.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Network failures: the stock price service fails, or the browser goes offline. */
class NetworkTest extends BaseTest {

    @Test
    void TC35_priceServiceError_holdingsPageStillWorks() {
        loginAsNewUser();
        String id = createPortfolio("Tech");
        openHoldings(id);
        buy("AAPL", "Apple", "10", "100");

        FakeStockApi.setFailing(true);   // price API now returns HTTP 500
        openHoldings(id);

        assertThat(page.locator("h1")).hasText("Tech");
        assertThat(holdingRows().first()).containsText("N/A");
    }

    @Test
    void TC36_priceServiceDown_marketSearchShowsError() throws Exception {
        loginAsNewUser();
        FakeStockApi.stop();   // nothing is listening on the price API port
        try {
            page.navigate(BASE_URL + "/market/search?symbol=AAPL");
            assertThat(page.locator(".alert-error")).containsText("Could not fetch");
        } finally {
            FakeStockApi.start();
        }
    }

    @Test
    void TC37_browserOffline_noPortfolioCreated() {
        loginAsNewUser();
        page.navigate(BASE_URL + "/portfolio");
        page.fill("#name", "Offline");

        context.setOffline(true);
        try {
            page.click("button:has-text('Create')");
        } catch (Exception e) {
            // the browser shows a network error, which is expected
        }
        context.setOffline(false);

        page.navigate(BASE_URL + "/portfolio");
        assertThat(page.locator("h2:has-text('Offline')")).hasCount(0);
        assertThat(page.locator("h1")).hasText("My Portfolios");
    }
}
