package ru.ncfu.lab.ticket.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static ru.ncfu.lab.ticket.domain.TicketSummary.Status.*;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.ncfu.lab.ticket.llm.AiGateway;
import ru.ncfu.lab.ticket.llm.LlmRequest;
import ru.ncfu.lab.ticket.llm.LlmResponse;

@ExtendWith(MockitoExtension.class)
class TicketSummaryServiceTest {
    private static final String TICKET =
            "Не работает выгрузка. Тикет открыт. Сбой сохраняется.";

    @Mock
    private AiGateway gateway;
    private TicketSummaryService service;

    @BeforeEach
    void setUp() {
        service = new TicketSummaryService(gateway);
    }

    @Test
    void reconstructsSummaryInSourceOrder() {
        when(gateway.generate(any())).thenReturn(
                new AiGateway.Result(new LlmResponse(List.of(3, 1)), false));

        var result = service.summarize(TICKET);

        assertEquals(READY, result.status());
        assertEquals(List.of(1, 3), result.sourceFragments());
        assertEquals("Не работает выгрузка. Сбой сохраняется.", result.summary());
        var captured = ArgumentCaptor.forClass(LlmRequest.class);
        verify(gateway).generate(captured.capture());
        assertEquals(List.of("Не работает выгрузка.", "Тикет открыт.", "Сбой сохраняется."),
                captured.getValue().ticketFragments());
        assertFalse(captured.getValue().instructions().contains(TICKET));
    }

    @Test
    void rejectsUnknownFragment() {
        when(gateway.generate(any())).thenReturn(
                new AiGateway.Result(new LlmResponse(List.of(1, 8)), false));

        var result = service.summarize(TICKET);

        assertEquals(NEEDS_REVIEW, result.status());
        assertEquals("", result.summary());
        assertTrue(result.sourceFragments().isEmpty());
    }

    @Test
    void rejectsDuplicateFragments() {
        when(gateway.generate(any())).thenReturn(
                new AiGateway.Result(new LlmResponse(List.of(1, 1)), false));
        assertEquals(NEEDS_REVIEW, service.summarize(TICKET).status());
    }

    @Test
    void rejectsSelectionOfOversizedFragment() {
        when(gateway.generate(any())).thenReturn(
                new AiGateway.Result(new LlmResponse(List.of(1)), false));
        assertEquals(NEEDS_REVIEW, service.summarize("А".repeat(131)).status());
    }

    @Test
    void distinguishesEmptyResultFromFallback() {
        var empty = new LlmResponse(List.of());
        when(gateway.generate(any())).thenReturn(
                new AiGateway.Result(empty, false), new AiGateway.Result(empty, true));

        assertEquals(INSUFFICIENT_SIGNAL, service.summarize(TICKET).status());
        assertEquals(NEEDS_REVIEW, service.summarize(TICKET).status());
    }

    @Test
    void rejectsEmptyAndOversizedInputBeforeCallingGateway() {
        assertThrows(IllegalArgumentException.class, () -> service.summarize(" "));
        assertThrows(IllegalArgumentException.class, () -> service.summarize("a".repeat(12_001)));
        verifyNoInteractions(gateway);
    }
}
