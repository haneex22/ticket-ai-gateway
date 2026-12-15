package ru.ncfu.lab.ticket;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import ru.ncfu.lab.ticket.client.InternalLlmClient;
import ru.ncfu.lab.ticket.client.OpenAiLlmClient;
import ru.ncfu.lab.ticket.llm.LlmFailure;
import ru.ncfu.lab.ticket.llm.LlmResponse;

@SpringBootTest
@AutoConfigureMockMvc
class TicketApiTest {
    private static final String TICKET =
            "{\"ticket\":\"Не открывается отчёт. Сбой сохраняется.\"}";

    @Autowired private MockMvc mvc;
    @MockBean private OpenAiLlmClient primary;
    @MockBean private InternalLlmClient fallback;

    @Test
    void exposesStableJsonContract() throws Exception {
        when(primary.generate(any())).thenReturn(new LlmResponse(List.of(1)));
        summarize(TICKET).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"))
                .andExpect(jsonPath("$.summary").value("Не открывается отчёт."))
                .andExpect(jsonPath("$.sourceFragments[0]").value(1));
    }

    @Test
    void rejectsBlankInputBeforeProviderCall() throws Exception {
        summarize("{\"ticket\":\" \"}").andExpect(status().isBadRequest());
        verify(primary, never()).generate(any());
        verify(fallback, never()).generate(any());
    }

    @Test
    void rejectsOversizedInputBeforeProviderCall() throws Exception {
        summarize("{\"ticket\":\"" + "а".repeat(12_001) + "\"}")
                .andExpect(status().isBadRequest());
        verify(primary, never()).generate(any());
        verify(fallback, never()).generate(any());
    }

    @Test
    void returnsReviewWhenPrimaryFails() throws Exception {
        when(primary.generate(any())).thenThrow(new LlmFailure(LlmFailure.Kind.TRANSIENT));
        when(fallback.generate(any())).thenReturn(new LlmResponse(List.of()));
        summarize(TICKET).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEEDS_REVIEW"))
                .andExpect(jsonPath("$.summary").value(""))
                .andExpect(jsonPath("$.sourceFragments").isEmpty());
    }

    @Test
    void hidesProviderDetailsWhenBothFail() throws Exception {
        when(primary.generate(any())).thenThrow(new LlmFailure(LlmFailure.Kind.PERMANENT));
        when(fallback.generate(any())).thenThrow(new LlmFailure(LlmFailure.Kind.PERMANENT));
        summarize(TICKET).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value("Ticket summarization is temporarily unavailable."));
    }

    private ResultActions summarize(String body) throws Exception {
        return mvc.perform(post("/api/v1/tickets/summary")
                .contentType(new MediaType("application", "json", java.nio.charset.StandardCharsets.UTF_8))
                .content(body));
    }
}
