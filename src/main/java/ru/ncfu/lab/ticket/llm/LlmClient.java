package ru.ncfu.lab.ticket.llm;

public interface LlmClient {
    LlmResponse generate(LlmRequest request) throws InterruptedException;
}
