package ru.ncfu.lab.ticket.client;

import java.util.List;
import org.springframework.stereotype.Component;
import ru.ncfu.lab.ticket.llm.LlmClient;
import ru.ncfu.lab.ticket.llm.LlmRequest;
import ru.ncfu.lab.ticket.llm.LlmResponse;

@Component("internal")
public class InternalLlmClient implements LlmClient {
    @Override
    public LlmResponse generate(LlmRequest request) {
        return new LlmResponse(List.of());
    }
}
