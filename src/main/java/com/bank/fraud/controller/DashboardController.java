package com.bank.fraud.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.ui.Model;

import jakarta.servlet.http.HttpSession;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    @GetMapping("/")
    public String home() {
        return "landing";
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, HttpSession session) {
        populateUserContext(model, session);
        return "dashboard";
    }

    @GetMapping("/operations")
    public String operations() {
        return "operations";
    }

    @GetMapping("/ml-insights")
    public String mlInsights() {
        return "ml-insights";
    }

    @GetMapping("/manual-transaction")
    public String manualTransaction(HttpSession session) {
        if (isAnalyst(session)) {
            return "redirect:/dashboard?readonly=1";
        }
        return "manual-transaction";
    }

    private boolean isAnalyst(HttpSession session) {
        String role = (String) session.getAttribute("authRole");
        return role != null && "Analyst".equalsIgnoreCase(role.trim());
    }

    private void populateUserContext(Model model, HttpSession session) {
        String user = (String) session.getAttribute("authUser");
        String role = (String) session.getAttribute("authRole");

        model.addAttribute("loggedInUser", user == null || user.isBlank() ? "Admin" : user);
        model.addAttribute("loggedInRole", role == null || role.isBlank() ? "Admin" : role);
        model.addAttribute("isAnalyst", isAnalyst(session));
    }
}
