package com.bank.fraud.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AuthController {

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String login(
        @RequestParam String username,
        @RequestParam(required = false) String password,
        @RequestParam(defaultValue = "Admin") String role,
        HttpSession session
    ) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return "redirect:/login?error=1";
        }

        session.setAttribute("authUser", username.trim());
        session.setAttribute("authRole", role == null || role.isBlank() ? "Admin" : role.trim());
        return "redirect:/dashboard";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(
        @RequestParam String fullName,
        @RequestParam String email,
        @RequestParam String username,
        @RequestParam String password,
        @RequestParam String confirmPassword
    ) {
        if (fullName == null || fullName.isBlank()
            || email == null || email.isBlank()
            || username == null || username.isBlank()
            || password == null || password.isBlank()
            || !password.equals(confirmPassword)) {
            return "redirect:/register?error=1";
        }

        return "redirect:/login?registered=1";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login?logout=1";
    }
}
