package com.stockportfolio.app.e2e;

import com.sun.net.httpserver.HttpServer;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Map;

/**
 * A small fake version of the Finnhub /quote API.
 * Prices are fixed so that P&L values can be checked exactly.
 * Unknown symbols return price 0, which is what the real Finnhub API does.
 */
public class FakeStockApi {

    static final Map<String, Double> PRICES = Map.of(
            "AAPL", 150.00,
            "MSFT", 400.00,
            "TSLA", 200.00);

    private static HttpServer server;
    private static boolean failing = false;

    public static void start() throws Exception {
        if (server != null) return;
        server = HttpServer.create(new InetSocketAddress(9099), 0);
        server.createContext("/quote", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            String symbol = query.split("symbol=")[1].split("&")[0];

            int status = 200;
            String body;
            if (failing) {
                status = 500;
                body = "{\"error\":\"server error\"}";
            } else {
                double price = PRICES.getOrDefault(symbol, 0.0);
                body = "{\"c\":" + price + ",\"h\":" + price + ",\"l\":" + price
                        + ",\"o\":" + price + ",\"pc\":" + price + ",\"d\":0,\"dp\":0}";
            }

            byte[] bytes = body.getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    public static void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    /** When true, every request gets a 500 error. */
    public static void setFailing(boolean value) {
        failing = value;
    }
}
