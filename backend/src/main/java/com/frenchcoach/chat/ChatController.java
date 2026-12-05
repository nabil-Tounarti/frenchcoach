package com.frenchcoach.chat;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService service;

    public ChatController(ChatService service) {
        this.service = service;
    }

    @GetMapping("/today")
    public ChatTodayDto today() {
        return service.today();
    }

    @PostMapping("/restart")
    public ChatTodayDto restart() {
        return service.restart();
    }

    @PostMapping("/messages")
    public ChatSendResponse send(@Valid @RequestBody ChatSendRequest request) {
        return service.send(request);
    }
}
