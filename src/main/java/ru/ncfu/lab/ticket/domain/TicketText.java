package ru.ncfu.lab.ticket.domain;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TicketText {
    public static final int MAX_LENGTH = 12_000;
    public static final int MAX_FRAGMENT_LENGTH = 130;
    public static final int MAX_SELECTED = 3;

    private TicketText() {}

    public static List<String> fragments(String ticket) {
        var sentences = BreakIterator.getSentenceInstance(Locale.forLanguageTag("ru"));
        List<String> fragments = new ArrayList<>();
        for (String line : ticket.split("\\R")) {
            sentences.setText(line);
            int begin = sentences.first();
            for (int end = sentences.next(); end != BreakIterator.DONE; end = sentences.next()) {
                String fragment = line.substring(begin, end).strip();
                if (!fragment.isEmpty()) {
                    fragments.add(fragment);
                }
                begin = end;
            }
        }
        return List.copyOf(fragments);
    }
}
