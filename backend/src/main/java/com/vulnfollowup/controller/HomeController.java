package com.vulnfollowup.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Página de inicio pública, para que al abrir la URL del backend no salga un 401
@RestController
public class HomeController {

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of("api", "VulnFollowUp", "health", "/api/health", "login", "/api/auth/login");
    }

}
