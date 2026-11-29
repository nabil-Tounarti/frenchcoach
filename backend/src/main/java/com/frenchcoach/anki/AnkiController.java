package com.frenchcoach.anki;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/anki")
public class AnkiController {

    private final AnkiService service;
    private final ErrorInboxService errorInbox;

    public AnkiController(AnkiService service, ErrorInboxService errorInbox) {
        this.service = service;
        this.errorInbox = errorInbox;
    }

    @GetMapping("/today")
    public AnkiTodayDto today() {
        return service.today();
    }

    @GetMapping("/cards")
    public List<AnkiCardDto> cards(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) String tag,
            @RequestParam(defaultValue = "false") boolean dueOnly) {
        return service.browse(q, source, tag, dueOnly);
    }

    @PostMapping("/cards")
    @ResponseStatus(HttpStatus.CREATED)
    public AnkiCardDto create(@Valid @RequestBody CreateAnkiCardRequest request) {
        return service.create(request);
    }

    @PostMapping("/cards/{id}/review")
    public AnkiReviewResponse review(@PathVariable Long id, @Valid @RequestBody AnkiReviewRequest request) {
        return service.review(id, request.quality());
    }

    @DeleteMapping("/cards/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    /**
     * Add a selected word or expression. The backend builds a complete card.
     */
    @PostMapping("/quick-add")
    @ResponseStatus(HttpStatus.CREATED)
    public QuickAddResponse quickAdd(@Valid @RequestBody QuickAddRequest request) {
        return service.quickAdd(request);
    }

    /**
     * Central inbox: corrections reported by the chat, writing and register
     * modules, waiting for the learner to add them to the deck.
     */
    @GetMapping("/inbox")
    public List<ErrorEntryDto> inbox() {
        return errorInbox.inbox();
    }

    @PostMapping("/inbox/{id}/add")
    public InboxAddResponse addFromInbox(@PathVariable Long id) {
        return errorInbox.add(id);
    }

    @DeleteMapping("/inbox/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dismiss(@PathVariable Long id) {
        errorInbox.dismiss(id);
    }
}
