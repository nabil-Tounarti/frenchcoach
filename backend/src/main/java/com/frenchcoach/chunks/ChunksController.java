package com.frenchcoach.chunks;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chunks")
public class ChunksController {

    private final ChunksService service;

    public ChunksController(ChunksService service) {
        this.service = service;
    }

    @GetMapping("/today")
    public ChunksTodayDto today() {
        return service.today();
    }

    @PostMapping("/{index}/anki")
    public ChunkAnkiResponse addToAnki(@PathVariable int index) {
        return service.addToAnki(index);
    }
}
