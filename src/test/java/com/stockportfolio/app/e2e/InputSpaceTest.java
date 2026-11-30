package com.stockportfolio.app.e2e;

import org.junit.jupiter.api.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Input space partitioning with Base Choice Coverage (BCC).
 *
 * Register form base choice: username = valid (3-50 chars), email = valid, password = valid (6+ chars)
 * Buy form base choice:      symbol = known (AAPL), name = filled, quantity = 10, price = 100
 *
 * Each test changes one characteristic away from the base choice.
 */
class InputSpaceTest extends BaseTest {

    void fillRegister(String username, String email, String password) {
        page.navigate(BASE_URL + "/auth/register");
        page.fill("#username", username);
        page.fill("#email", email);
        page.fill("#password", password);
        page.click("button:has-text('Create Account')");
    }

    // ----- Register form -----

    @Test
    void TC11_register_baseChoice_allValid() {
        String user = newUsername();
        fillRegister(user, user + "@test.com", "secret123");
        assertThat(page).hasURL(BASE_URL + "/auth/login?registered=true");
    }

    @Test
    void TC12_register_usernameTooShort_showsError() {
        fillRegister("ab", "ab@test.com", "secret123");
        assertThat(page.locator(".alert-error")).isVisible();
        assertThat(page.locator("h1")).hasText("📈 StockFolio");   // still on the register page
    }

    @Test
    void TC13_register_password5Chars_showsError() {
        String user = newUsername();
        fillRegister(user, user + "@test.com", "12345");
        assertThat(page.locator(".alert-error")).isVisible();
    }

    @Test
    void TC14_register_password6Chars_boundary_accepted() {
        String user = newUsername();
        fillRegister(user, user + "@test.com", "123456");
        assertThat(page).hasURL(BASE_URL + "/auth/login?registered=true");
    }

    @Test
    void TC15_register_duplicateUsername_showsError() {
        String user = newUsername();
        fillRegister(user, user + "@test.com", "secret123");
        fillRegister(user, "other_" + user + "@test.com", "secret123");
        assertThat(page.locator(".alert-error")).hasText("Username already taken");
    }

    // ----- Buy form -----

    @Test
    void TC16_buy_baseChoice_added() {
        loginAsNewUser();
        openHoldings(createPortfolio("Tech"));
        buy("AAPL", "Apple", "10", "100");
        assertThat(holdingRows()).hasCount(1);
        assertThat(holdingRows().first()).containsText("AAPL");
    }

    @Test
    void TC17_buy_quantityOne_boundary_added() {
        loginAsNewUser();
        openHoldings(createPortfolio("Tech"));
        buy("MSFT", "Microsoft", "1", "300");
        assertThat(holdingRows().first().locator("td").nth(2)).hasText("1");
    }

    @Test
    void TC18_buy_symbolLongerThan10_showsError() {
        loginAsNewUser();
        String id = createPortfolio("Tech");
        openHoldings(id);
        buy("ABCDEFGHIJK", "Too long", "1", "10");

        assertThat(page.locator(".alert-error")).isVisible();
        openHoldings(id);
        assertThat(holdingRows()).hasCount(0);
    }

    @Test
    void TC19_buy_unknownSymbol_showsError() {
        loginAsNewUser();
        String id = createPortfolio("Tech");
        openHoldings(id);
        buy("ZZZZQ", "Fake", "1", "10");

        assertThat(page.locator(".alert-error")).isVisible();
        openHoldings(id);
        assertThat(holdingRows()).hasCount(0);
    }

    @Test
    void TC20_marketSearch_unknownSymbol_showsError() {
        loginAsNewUser();
        page.navigate(BASE_URL + "/market/search?symbol=ZZZZQ");
        assertThat(page.locator(".alert-error")).isVisible();
    }
}
