package com.ownly.backend.controller;

import com.ownly.backend.dto.DomainDtos.DashboardResponse;
import com.ownly.backend.dto.DomainDtos.GlobalSearchResponse;
import com.ownly.backend.security.SecurityUtils;
import com.ownly.backend.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DashboardController {

    private final DashboardService dashboardService;
    private final SecurityUtils securityUtils;

    public DashboardController(DashboardService dashboardService, SecurityUtils securityUtils) {
        this.dashboardService = dashboardService;
        this.securityUtils = securityUtils;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> dashboard() {
        return ResponseEntity.ok(dashboardService.buildDashboard(securityUtils.currentUserId()));
    }

    @GetMapping("/search")
    public ResponseEntity<GlobalSearchResponse> search(@RequestParam("q") String q) {
        return ResponseEntity.ok(dashboardService.globalSearch(securityUtils.currentUserId(), q));
    }
}
