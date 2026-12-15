package ru.ncfu.lab.ticket.llm;

import java.util.List;

public record LlmRequest(String instructions, List<String> ticketFragments) {}
