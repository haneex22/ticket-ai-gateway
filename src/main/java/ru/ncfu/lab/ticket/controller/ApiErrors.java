package ru.ncfu.lab.ticket.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.ncfu.lab.ticket.domain.TicketText;
import ru.ncfu.lab.ticket.llm.LlmFailure;

@RestControllerAdvice
class ApiErrors {
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ProblemDetail invalidRequest() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Expected a non-blank JSON ticket with at most " + TicketText.MAX_LENGTH
                        + " characters.");
    }

    @ExceptionHandler(LlmFailure.class)
    ProblemDetail providerUnavailable() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Ticket summarization is temporarily unavailable.");
    }
}
