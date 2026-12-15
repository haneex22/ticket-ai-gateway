package ru.ncfu.lab.ticket.controller;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.ncfu.lab.ticket.dto.TicketRequest;
import ru.ncfu.lab.ticket.dto.TicketResponse;
import ru.ncfu.lab.ticket.service.TicketSummaryService;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {
    private final TicketSummaryService service;

    public TicketController(TicketSummaryService service) {
        this.service = service;
    }

    @PostMapping("/summary")
    public TicketResponse summarize(@Valid @RequestBody TicketRequest request) {
        return TicketResponse.from(service.summarize(request.ticket()));
    }
}
