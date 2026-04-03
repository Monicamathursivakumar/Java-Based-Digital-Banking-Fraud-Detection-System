package com.bank.fraud.controller;

import com.bank.fraud.service.SimulationEngineService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/simulation")
@RequiredArgsConstructor
public class SimulationController {

    private final SimulationEngineService simulationEngineService;

    @PostMapping("/toggle")
    public ResponseEntity<String> toggleSimulation(@RequestParam boolean enabled, HttpSession session) {
        if (isAnalyst(session)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Analyst role is view-only.");
        }
        simulationEngineService.setSimulationEnabled(enabled);
        return ResponseEntity.ok("Simulation enabled: " + enabled);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of("enabled", simulationEngineService.isSimulationEnabled()));
    }

    private boolean isAnalyst(HttpSession session) {
        String role = (String) session.getAttribute("authRole");
        return role != null && "Analyst".equalsIgnoreCase(role.trim());
    }
}
