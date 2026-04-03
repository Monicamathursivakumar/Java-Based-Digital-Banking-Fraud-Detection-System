package com.bank.fraud.service;

import com.bank.fraud.model.EmployeeAccount;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class EmployeeAdminService {

    private final AtomicLong sequence = new AtomicLong(1000);
    private final CopyOnWriteArrayList<EmployeeAccount> employees = new CopyOnWriteArrayList<>();

    public EmployeeAdminService() {
        addEmployee("System Administrator", "admin@fraudguard.local", "admin", "Admin");
        addEmployee("Fraud Analyst", "analyst@fraudguard.local", "analyst", "Analyst");
    }

    public List<EmployeeAccount> listEmployees() {
        return employees.stream()
                .sorted(Comparator.comparing(EmployeeAccount::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public synchronized EmployeeAccount addEmployee(String fullName, String email, String username, String role) {
        EmployeeAccount employee = new EmployeeAccount();
        employee.setId(sequence.incrementAndGet());
        employee.setFullName(fullName.trim());
        employee.setEmail(email.trim().toLowerCase(Locale.ROOT));
        employee.setUsername(username.trim().toLowerCase(Locale.ROOT));
        employee.setRole(normalizeRole(role));
        employee.setStatus("Active");
        employee.setCreatedAt(LocalDateTime.now());
        employees.add(employee);
        return employee;
    }

    public boolean emailExists(String email) {
        String value = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return employees.stream().anyMatch(e -> e.getEmail() != null && e.getEmail().equalsIgnoreCase(value));
    }

    public boolean usernameExists(String username) {
        String value = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        return employees.stream().anyMatch(e -> e.getUsername() != null && e.getUsername().equalsIgnoreCase(value));
    }

    public synchronized RemoveEmployeeResult removeEmployee(long employeeId) {
        Optional<EmployeeAccount> candidate = employees.stream()
                .filter(e -> e.getId() == employeeId)
                .findFirst();

        if (candidate.isEmpty()) {
            return RemoveEmployeeResult.NOT_FOUND;
        }

        EmployeeAccount employee = candidate.get();
        boolean targetIsAdmin = "Admin".equalsIgnoreCase(employee.getRole());
        if (targetIsAdmin) {
            long adminCount = employees.stream()
                    .filter(e -> "Admin".equalsIgnoreCase(e.getRole()))
                    .count();
            if (adminCount <= 1) {
                return RemoveEmployeeResult.LAST_ADMIN_BLOCKED;
            }
        }

        employees.remove(employee);
        return RemoveEmployeeResult.REMOVED;
    }

    public enum RemoveEmployeeResult {
        REMOVED,
        NOT_FOUND,
        LAST_ADMIN_BLOCKED
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return "Analyst";
        }
        return "Admin".equalsIgnoreCase(role.trim()) ? "Admin" : "Analyst";
    }
}
