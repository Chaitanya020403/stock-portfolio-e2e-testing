package com.stockportfolio.app.e2e;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Logic coverage with Correlated Active Clause Coverage (CACC).
 *
 * P1 (Buy button, client side):  enabled = s && n && q && p
 *    s = symbol filled, n = name filled, q = quantity > 0, p = price > 0
 *    For an AND predicate, CACC needs the all-true row plus one row per clause
 *    where only that clause is false (it is then the clause that decides the result).
 *
 * P2 (page access, server side):  allowed = loggedIn && ownsPortfolio
 */
class LogicCoverageTest extends BaseTest {

    @ParameterizedTest(name = "TC21 Buy button s={0} n={1} q={2} p={3} -> enabled={4}")
    @CsvSource({
            "AAPL, Apple, 10, 100, true",    // all clauses true
            "'',   Apple, 10, 100, false",   // s decides
            "AAPL, '',    10, 100, false",   // n decides
            "AAPL, Apple, 0,  100, false",   // q decides
            "AAPL, Apple, 10, 0,   false"    // p decides
    })
    void TC21_buyButton_CACC(String symbol, String name, String qty, String price, boolean enabled) {
        loginAsNewUser();
        openHoldings(createPortfolio("Tech"));

        page.fill("#buySymbol", symbol);
        page.fill("#buyName", name);
        page.fill("#buyQty", qty);
        page.fill("#buyPrice", price);

        if (enabled) {
            assertThat(page.locator("#buyBtn")).isEnabled();
        } else {
            assertThat(page.locator("#buyBtn")).isDisabled();
        }
    }

    @Test
    void TC22_loggedIn_butNotOwner_cannotSeePortfolio() {
        // owner = true, loggedIn = true -> allowed
        loginAsNewUser();
        String id = createPortfolio("Secret");
        openHoldings(id);
        assertThat(page.locator("h1")).hasText("Secret");

        // owner = false, loggedIn = true -> denied
        context.clearCookies();
        loginAsNewUser();
        openHoldings(id);
        assertThat(page.locator("h1:has-text('Secret')")).hasCount(0);
    }
}
