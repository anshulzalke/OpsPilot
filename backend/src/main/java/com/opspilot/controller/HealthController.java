package com.opspilot.controller;

import com.opspilot.dto.common.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Integer dbCheck = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        Integer roleCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM roles", Integer.class);
        Integer categoryCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM categories", Integer.class);
        Integer slaPolicyCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM sla_policies", Integer.class);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("service", "opspilot-backend");
        payload.put("status", (dbCheck != null && dbCheck == 1) ? "UP" : "DEGRADED");
        payload.put("database", "MySQL 8");
        payload.put("seedStatus", Map.of(
                "roles", roleCount != null ? roleCount : 0,
                "categories", categoryCount != null ? categoryCount : 0,
                "slaPolicies", slaPolicyCount != null ? slaPolicyCount : 0
        ));

        return ResponseEntity.ok(ApiResponse.ok("OpsPilot backend is operational", payload));
    }
}
