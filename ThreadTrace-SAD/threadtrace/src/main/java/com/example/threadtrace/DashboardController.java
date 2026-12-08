package com.example.threadtrace;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final OperationsService operations;
    public DashboardController(OperationsService operations) { this.operations = operations; }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("stats", operations.dashboard());
        model.addAttribute("expiring", operations.expiringEvidence(30));
        return "dashboard";
    }
}
