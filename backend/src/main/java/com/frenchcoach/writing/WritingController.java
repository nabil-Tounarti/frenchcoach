package com.frenchcoach.writing;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/writing")
public class WritingController {

    private final WritingService service;

    public WritingController(WritingService service) {
        this.service = service;
    }

    @GetMapping("/today")
    public WritingTodayDto today() {
        return service.today();
    }

    @PostMapping("/submissions")
    public WritingTodayDto submit(@Valid @RequestBody WritingSubmissionRequest request) {
        return service.submit(request);
    }
}
