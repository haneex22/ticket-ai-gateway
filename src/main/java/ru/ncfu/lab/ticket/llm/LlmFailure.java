package ru.ncfu.lab.ticket.llm;

public class LlmFailure extends RuntimeException {
    public enum Kind {
        TRANSIENT,
        TIMEOUT,
        OVERLOADED,
        PERMANENT,
        INTERRUPTED
    }

    private final Kind kind;

    public LlmFailure(Kind kind) {
        super(kind.name());
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    public boolean retryable() {
        return kind == Kind.TIMEOUT || kind == Kind.TRANSIENT;
    }
}
