package com.bank.fraud.controller;

import com.bank.fraud.service.EmployeeAdminService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AdminEmployeeController {

    private final EmployeeAdminService employeeAdminService;

    @GetMapping("/admin/employees")
    public String employees(Model model, HttpSession session) {
        if (isAnalyst(session)) {
            return "redirect:/dashboard?readonly=1";
        }

        model.addAttribute("employees", employeeAdminService.listEmployees());
        return "employee-management";
    }

    @PostMapping("/admin/employees")
    public String addEmployee(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String username,
            @RequestParam String role,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        if (isAnalyst(session)) {
            return "redirect:/dashboard?readonly=1";
        }

        if (fullName == null || fullName.isBlank() || email == null || email.isBlank() || username == null || username.isBlank()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Full name, email, and username are required.");
            return "redirect:/admin/employees";
        }

        if (!("Admin".equalsIgnoreCase(role) || "Analyst".equalsIgnoreCase(role))) {
            redirectAttributes.addFlashAttribute("errorMessage", "Role must be Admin or Analyst.");
            return "redirect:/admin/employees";
        }

        if (employeeAdminService.emailExists(email)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Email is already registered.");
            return "redirect:/admin/employees";
        }

        if (employeeAdminService.usernameExists(username)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Username is already registered.");
            return "redirect:/admin/employees";
        }

        employeeAdminService.addEmployee(fullName, email, username, role);
        redirectAttributes.addFlashAttribute("successMessage", "Employee added successfully.");
        return "redirect:/admin/employees";
    }

    @PostMapping("/admin/employees/remove")
    public String removeEmployee(
            @RequestParam long employeeId,
            HttpSession session,
            RedirectAttributes redirectAttributes
    ) {
        if (isAnalyst(session)) {
            return "redirect:/dashboard?readonly=1";
        }

        EmployeeAdminService.RemoveEmployeeResult result = employeeAdminService.removeEmployee(employeeId);
        if (result == EmployeeAdminService.RemoveEmployeeResult.REMOVED) {
            redirectAttributes.addFlashAttribute("successMessage", "Employee removed successfully.");
        } else if (result == EmployeeAdminService.RemoveEmployeeResult.LAST_ADMIN_BLOCKED) {
            redirectAttributes.addFlashAttribute("errorMessage", "Cannot remove the last admin account.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Employee not found.");
        }

        return "redirect:/admin/employees";
    }

    private boolean isAnalyst(HttpSession session) {
        String currentRole = (String) session.getAttribute("authRole");
        return currentRole != null && "Analyst".equalsIgnoreCase(currentRole.trim());
    }
}
