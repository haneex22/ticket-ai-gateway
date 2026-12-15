package ru.ncfu.lab.ticket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.ncfu.lab.ticket.domain.TicketText;

public record TicketRequest(@NotBlank @Size(max = TicketText.MAX_LENGTH) String ticket) {}
