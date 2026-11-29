package com.frenchcoach.register;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/register")
public class RegisterController {

    private final RegisterService service;

    public RegisterController(RegisterService service) {
        this.service = service;
    }

    @GetMapping("/today")
    public RegisterTodayDto today() {
        return service.today();
    }

    @PostMapping("/attempts")
    public RegisterTodayDto submit(@Valid @RequestBody RegisterAttemptRequest request) {
        return service.submit(request);
    }
}
