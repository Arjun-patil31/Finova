package com.finova.common;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
@Tag(name = "Public", description = "Public platform metadata")
public class PublicController {

    @GetMapping("/status")
    @Operation(summary = "Get public platform status")
    public ApiResponse<Map<String, Object>> status() {
        return ApiResponse.ok(Map.of(
                "name", "Finova Digital Banking & Loan Management System",
                "mode", "SIMULATED_DEMONSTRATION",
                "timestamp", Instant.now()
        ));
    }
}
