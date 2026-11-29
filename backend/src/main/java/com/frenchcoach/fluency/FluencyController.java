package com.frenchcoach.fluency;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fluency")
public class FluencyController {

    private final FluencyService service;

    public FluencyController(FluencyService service) {
        this.service = service;
    }

    @GetMapping("/today")
    public FluencyTodayDto today() {
        return service.today();
    }

    @PostMapping("/attempts")
    public FluencyTodayDto submit(@Valid @RequestBody FluencyAttemptRequest request) {
        return service.submit(request);
    }
}
