package com.stockportfolio.app.repository;

import com.stockportfolio.app.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByPortfolioIdOrderByExecutedAtDesc(Long portfolioId);

    // also loads the portfolio, so the admin page can show the portfolio name
    @Query("SELECT t FROM Transaction t JOIN FETCH t.portfolio ORDER BY t.executedAt DESC")
    List<Transaction> findAllWithPortfolio();
}
