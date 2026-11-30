package com.stockportfolio.app.e2e;

import com.microsoft.playwright.Response;
import org.junit.jupiter.api.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Role based access: ADMIN vs normal USER. */
class AdminTest extends BaseTest {

    @Test
    void TC09_admin_canOpenDashboard() {
        String admin = newUsername();
        register(admin);
        makeAdmin(admin);
        login(admin);

        page.click("nav a:has-text('Admin')");
        assertThat(page.locator("h1")).hasText("Admin Dashboard");
        assertThat(page.locator("table").first()).containsText(admin);
    }

    @Test
    void TC10_normalUser_cannotOpenAdmin() {
        loginAsNewUser();
        assertThat(page.locator("nav a:has-text('Admin')")).hasCount(0);

        Response response = page.navigate(BASE_URL + "/admin");
        assertEquals(403, response.status());
        assertThat(page.locator("h1:has-text('Admin Dashboard')")).hasCount(0);
    }
}
