package com.stockportfolio.app.controller;

import com.stockportfolio.app.dto.LoginRequest;
import com.stockportfolio.app.dto.RegisterRequest;
import com.stockportfolio.app.security.JwtUtil;
import com.stockportfolio.app.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final JwtUtil jwtUtil;

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerRequest", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute RegisterRequest request,
                           BindingResult result, Model model) {
        if (result.hasErrors()) {
            model.addAttribute("error", result.getFieldErrors().get(0).getDefaultMessage());
            return "auth/register";
        }
        try {
            authService.register(request);
            return "redirect:/auth/login?registered=true";
        } catch (Exception e) {
            model.addAttribute("error", e.getMessage());
            return "auth/register";
        }
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        model.addAttribute("loginRequest", new LoginRequest());
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@Valid @ModelAttribute LoginRequest request,
                        HttpServletResponse response,
                        Model model) {
        try {
            String token = authService.login(request);
            // Use raw header to include SameSite=Lax (Jakarta Cookie API lacks setSameSite)
            response.addHeader("Set-Cookie",
                    "jwt=" + token + "; Path=/; HttpOnly; Max-Age=86400; SameSite=Lax");
            return "redirect:/portfolio";
        } catch (Exception e) {
            model.addAttribute("error", "Invalid username or password");
            return "auth/login";
        }
    }

    @GetMapping("/logout")
    public String logout(@CookieValue(name = "jwt", required = false) String token,
                         HttpServletResponse response) {
        if (token != null) {
            jwtUtil.invalidate(token);
        }
        response.addHeader("Set-Cookie",
                "jwt=; Path=/; HttpOnly; Max-Age=0; SameSite=Lax");
        return "redirect:/auth/login";
    }
}
