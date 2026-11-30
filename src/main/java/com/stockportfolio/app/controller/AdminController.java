package com.stockportfolio.app.controller;

import com.stockportfolio.app.repository.PortfolioRepository;
import com.stockportfolio.app.repository.TransactionRepository;
import com.stockportfolio.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final PortfolioRepository portfolioRepository;
    private final TransactionRepository transactionRepository;

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("userCount", userRepository.count());
        model.addAttribute("portfolioCount", portfolioRepository.count());
        model.addAttribute("transactions", transactionRepository.findAllWithPortfolio());
        return "admin/dashboard";
    }
}
