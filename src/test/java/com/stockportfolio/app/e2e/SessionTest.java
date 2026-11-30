package com.stockportfolio.app.e2e;

import com.microsoft.playwright.options.Cookie;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

import java.util.Date;
import java.util.List;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * Session data based testing: the login session is a JWT stored in the "jwt" cookie.
 * We remove, change, forge and replay that cookie and check the server's reaction.
 */
class SessionTest extends BaseTest {

    @Value("${jwt.secret}")
    String realSecret;

    void setJwtCookie(String token) {
        context.clearCookies();
        context.addCookies(List.of(new Cookie("jwt", token).setUrl(BASE_URL)));
    }

    String getJwtCookie() {
        return context.cookies().stream()
                .filter(c -> c.name.equals("jwt"))
                .findFirst().get().value;
    }

    String makeToken(String username, String secret, long expiresInMillis) {
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiresInMillis))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes()), SignatureAlgorithm.HS256)
                .compact();
    }

    void assertNoAccess() {
        page.navigate(BASE_URL + "/portfolio");
        assertThat(page.locator("h1:has-text('My Portfolios')")).hasCount(0);
    }

    @Test
    void TC30_noCookie_redirectsToLogin() {
        page.navigate(BASE_URL + "/portfolio");
        assertThat(page).hasURL(BASE_URL + "/auth/login");
    }

    @Test
    void TC31_tamperedToken_noAccess() {
        loginAsNewUser();
        String token = getJwtCookie();
        // change the last character of the signature
        char last = token.charAt(token.length() - 1);
        setJwtCookie(token.substring(0, token.length() - 1) + (last == 'A' ? 'B' : 'A'));
        assertNoAccess();
    }

    @Test
    void TC32_forgedToken_wrongSecret_noAccess() {
        String user = newUsername();
        register(user);
        setJwtCookie(makeToken(user, "this-is-not-the-real-secret-key-1234567890", 60000));
        assertNoAccess();
    }

    @Test
    void TC33_expiredToken_noAccess() {
        String user = newUsername();
        register(user);
        setJwtCookie(makeToken(user, realSecret, -60000));   // expired a minute ago
        assertNoAccess();
    }

    @Test
    void TC34_oldTokenReusedAfterLogout_noAccess() {
        loginAsNewUser();
        String token = getJwtCookie();
        page.click("nav a:has-text('Logout')");

        setJwtCookie(token);   // someone replays the saved cookie
        assertNoAccess();
    }
}
