package com.frenchcoach.theme;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/theme")
public class ThemeController {

    private final ThemeService service;

    public ThemeController(ThemeService service) {
        this.service = service;
    }

    @GetMapping("/current")
    public ThemeDto current() {
        return service.current();
    }

    @PostMapping("/regenerate")
    public ThemeDto regenerate() {
        return service.regenerate();
    }
}
