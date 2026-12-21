package com.finova.common;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards React Router SPA client routes to index.html when frontend assets
 * are bundled inside Spring Boot's unified single-URL container.
 * API endpoints under /api/** remain unaffected.
 */
@Controller
public class SpaForwardingController {

    @GetMapping({
            "/",
            "/login",
            "/register",
            "/forgot-password",
            "/reset-password",
            "/verify-email",
            "/403",
            "/404",
            "/dashboard",
            "/dashboard/**",
            "/officer",
            "/officer/**",
            "/admin",
            "/admin/**"
    })
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
