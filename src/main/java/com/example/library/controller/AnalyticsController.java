package com.example.library.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.security.access.prepost.PreAuthorize;

@Controller
@RequestMapping("/admin/analytics")
public class AnalyticsController {

    @GetMapping
    public String analytics() {
        // Redirect to the combined reports/analytics page
        return "redirect:/admin/reports";
    }
}
