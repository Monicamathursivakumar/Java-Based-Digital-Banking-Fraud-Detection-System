package com.bank.fraud.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalControllerAdvice {

    @ModelAttribute("currentUri")
    public String currentUri(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("authRole")
    public String authRole(HttpSession session) {
        String role = (String) session.getAttribute("authRole");
        return role == null || role.isBlank() ? "Admin" : role.trim();
    }

    @ModelAttribute("isAnalyst")
    public boolean isAnalyst(HttpSession session) {
        String role = (String) session.getAttribute("authRole");
        return role != null && "Analyst".equalsIgnoreCase(role.trim());
    }
}
