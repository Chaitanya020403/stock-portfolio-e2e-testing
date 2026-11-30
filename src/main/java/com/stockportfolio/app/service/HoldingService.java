package com.stockportfolio.app.service;

import com.stockportfolio.app.dto.HoldingRequest;
import com.stockportfolio.app.entity.*;
import com.stockportfolio.app.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class HoldingService {

    private final HoldingRepository holdingRepository;
    private final TransactionRepository transactionRepository;
    private final PortfolioService portfolioService;
    private final MarketService marketService;

    public List<Holding> getHoldings(Long portfolioId) {
        portfolioService.getPortfolioById(portfolioId);
        return holdingRepository.findByPortfolioId(portfolioId);
    }

    public Holding addHolding(Long portfolioId, HoldingRequest request) {
        Portfolio portfolio = portfolioService.getPortfolioById(portfolioId);

        // only allow real stocks that the price service knows
        Map<String, Object> quote = marketService.getStockQuote(request.getStockSymbol());
        if (!quote.containsKey("currentPrice")) {
            throw new IllegalArgumentException(quote.get("error").toString());
        }

        Holding holding = new Holding();
        holding.setStockSymbol(request.getStockSymbol().toUpperCase());
        holding.setStockName(request.getStockName());
        holding.setQuantity(request.getQuantity());
        holding.setBuyPrice(request.getBuyPrice());
        holding.setPortfolio(portfolio);

        holdingRepository.save(holding);

        Transaction tx = new Transaction();
        tx.setStockSymbol(request.getStockSymbol().toUpperCase());
        tx.setAction(Transaction.ActionType.BUY);
        tx.setQuantity(request.getQuantity());
        tx.setPrice(request.getBuyPrice());
        tx.setPortfolio(portfolio);
        transactionRepository.save(tx);

        log.info("BUY {} x {} at {} in portfolio {}",
                request.getQuantity(), request.getStockSymbol(),
                request.getBuyPrice(), portfolioId);
        return holding;
    }

    /** Sells some (or all) shares of a holding at the current market price. */
    public void removeHolding(Long portfolioId, Long holdingId, Integer quantity) {
        portfolioService.getPortfolioById(portfolioId);
        Holding holding = holdingRepository.findById(holdingId)
                .orElseThrow(() -> new RuntimeException("Holding not found"));

        // the holding must belong to this portfolio (which the user owns)
        if (!holding.getPortfolio().getId().equals(portfolioId)) {
            throw new AccessDeniedException("Access denied");
        }

        if (quantity == null) {
            quantity = holding.getQuantity();   // sell everything
        }
        if (quantity < 1 || quantity > holding.getQuantity()) {
            throw new IllegalArgumentException("You can sell between 1 and " + holding.getQuantity() + " shares");
        }

        // use the market price; fall back to the buy price if the price service is down
        BigDecimal price = holding.getBuyPrice();
        Map<String, Object> quote = marketService.getStockQuote(holding.getStockSymbol());
        if (quote.containsKey("currentPrice")) {
            price = new BigDecimal(quote.get("currentPrice").toString()).setScale(2, RoundingMode.HALF_UP);
        }

        Transaction tx = new Transaction();
        tx.setStockSymbol(holding.getStockSymbol());
        tx.setAction(Transaction.ActionType.SELL);
        tx.setQuantity(quantity);
        tx.setPrice(price);
        tx.setPortfolio(holding.getPortfolio());
        transactionRepository.save(tx);

        if (quantity.equals(holding.getQuantity())) {
            holdingRepository.delete(holding);
        } else {
            holding.setQuantity(holding.getQuantity() - quantity);
            holdingRepository.save(holding);
        }
        log.info("SELL {} x {} at {} from portfolio {}", quantity, holding.getStockSymbol(), price, portfolioId);
    }

    public List<Transaction> getTransactions(Long portfolioId) {
        portfolioService.getPortfolioById(portfolioId);
        return transactionRepository.findByPortfolioIdOrderByExecutedAtDesc(portfolioId);
    }
}
