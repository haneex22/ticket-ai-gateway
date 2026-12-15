package ru.ncfu.lab.ticket.dto;

import java.util.List;
import ru.ncfu.lab.ticket.domain.TicketSummary;

public record TicketResponse(TicketSummary.Status status, String summary,
                             List<Integer> sourceFragments) {
    public static TicketResponse from(TicketSummary result) {
        return new TicketResponse(result.status(), result.summary(), result.sourceFragments());
    }
}
