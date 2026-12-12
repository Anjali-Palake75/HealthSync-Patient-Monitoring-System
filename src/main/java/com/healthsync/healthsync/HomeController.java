package com.healthsync.healthsync;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(Model model) {

        model.addAttribute("projectName", "HealthSync");

        model.addAttribute(
            "message",
            "Real-Time Patient Management System"
        );

        return "home";
    }
}