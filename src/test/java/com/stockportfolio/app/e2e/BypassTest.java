package com.stockportfolio.app.e2e;

import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.RequestOptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Bypass testing: requests are sent straight to the server, skipping the
 * checks done in the browser (disabled Buy button, min="1", type="email", ...).
 * The server must still reject bad input.
 *
 * Levels: value level, parameter level, control-flow level.
 */
class BypassTest extends BaseTest {

    /** Uses the same cookies as the logged-in browser page. */
    APIRequestContext api() {
        return context.request();
    }

    APIResponse post(String path, FormData form) {
        return api().post(BASE_URL + path, RequestOptions.create().setForm(form).setMaxRedirects(0));
    }

    FormData buyForm(String symbol, String qty, String price) {
        FormData form = FormData.create().set("stockSymbol", symbol).set("stockName", "Test");
        if (qty != null) form.set("quantity", qty);
        if (price != null) form.set("buyPrice", price);
        return form;
    }

    // ----- value level -----

    @Test
    void TC23_value_negativeQuantity_rejected() {
        loginAsNewUser();
        String id = createPortfolio("Tech");
        post("/portfolio/" + id + "/holdings/add", buyForm("AAPL", "-5", "100"));
        assertEquals(0, countHoldingsInDb(id));
    }

    @Test
    void TC24_value_zeroPrice_rejected() {
        loginAsNewUser();
        String id = createPortfolio("Tech");
        post("/portfolio/" + id + "/holdings/add", buyForm("AAPL", "10", "0"));
        assertEquals(0, countHoldingsInDb(id));
    }

    @Test
    void TC25_value_invalidEmailAndShortPassword_notRegistered() {
        String user = newUsername();
        post("/auth/register", FormData.create()
                .set("username", user).set("email", "not-an-email").set("password", "1"));

        int count = jdbc.queryForObject("SELECT COUNT(*) FROM users WHERE username = ?", Integer.class, user);
        assertEquals(0, count);
    }

    // ----- parameter level -----

    @Test
    void TC26_parameter_missingQuantity_rejected() {
        loginAsNewUser();
        String id = createPortfolio("Tech");
        post("/portfolio/" + id + "/holdings/add", buyForm("AAPL", null, "100"));
        assertEquals(0, countHoldingsInDb(id));
    }

    @Test
    void TC27_parameter_sellOtherUsersHolding_rejected() {
        // victim buys a stock
        loginAsNewUser();
        String victimPortfolio = createPortfolio("Victim");
        openHoldings(victimPortfolio);
        buy("AAPL", "Apple", "10", "100");
        String victimHolding = jdbc.queryForObject(
                "SELECT id FROM holdings WHERE portfolio_id = ?", String.class, Long.parseLong(victimPortfolio));

        // attacker uses their OWN portfolio id with the victim's holding id
        context.clearCookies();
        loginAsNewUser();
        String attackerPortfolio = createPortfolio("Attacker");
        post("/portfolio/" + attackerPortfolio + "/holdings/remove/" + victimHolding, FormData.create());

        assertEquals(1, countHoldingsInDb(victimPortfolio));
    }

    @Test
    void TC28_parameter_deleteOtherUsersPortfolio_rejected() {
        loginAsNewUser();
        String victimPortfolio = createPortfolio("Victim");

        context.clearCookies();
        loginAsNewUser();
        post("/portfolio/delete/" + victimPortfolio, FormData.create());

        int count = jdbc.queryForObject("SELECT COUNT(*) FROM portfolios WHERE id = ?",
                Integer.class, Long.parseLong(victimPortfolio));
        assertEquals(1, count);
    }

    // ----- control-flow level -----

    @Test
    void TC29_controlFlow_buyWithoutLogin_rejected() {
        loginAsNewUser();
        String id = createPortfolio("Tech");

        context.clearCookies();   // skip the login step
        post("/portfolio/" + id + "/holdings/add", buyForm("AAPL", "10", "100"));

        assertEquals(0, countHoldingsInDb(id));
    }
}
