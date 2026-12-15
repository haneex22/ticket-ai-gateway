package ru.ncfu.lab.ticket.domain;

import java.util.List;

public record TicketSummary(Status status, String summary, List<Integer> sourceFragments) {
    public enum Status { READY, INSUFFICIENT_SIGNAL, NEEDS_REVIEW }
}
