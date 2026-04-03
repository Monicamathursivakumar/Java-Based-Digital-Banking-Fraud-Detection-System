package com.bank.fraud.controller;

import com.bank.fraud.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping("/alerts")
    public String viewAlerts(Model model) {
        model.addAttribute("alerts", alertService.getAllAlerts());
        return "alerts";
    }
}
