package com.vulnfollowup.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vulnfollowup.dto.DashboardSummary;
import com.vulnfollowup.service.DashboardService;

// Cualquier usuario autenticado
@RestController
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/api/dashboard/summary")
    public DashboardSummary summary() {
        return dashboardService.summary();
    }

}
