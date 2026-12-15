package ru.ncfu.lab.ticket.client;

import static ru.ncfu.lab.ticket.domain.TicketText.MAX_FRAGMENT_LENGTH;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import ru.ncfu.lab.ticket.config.LlmProperties;
import ru.ncfu.lab.ticket.config.LlmProperties.EmulatorMode;
import ru.ncfu.lab.ticket.llm.LlmClient;
import ru.ncfu.lab.ticket.llm.LlmFailure;
import ru.ncfu.lab.ticket.llm.LlmRequest;
import ru.ncfu.lab.ticket.llm.LlmResponse;

/** Deterministic local emulator. */
@Component("openai-emulated")
public class OpenAiLlmClient implements LlmClient {
    private static final Pattern PROBLEM = cue(
            "ошибк|проблем|не уда[её]тся|не работает|не открыва|не отобража");
    private static final Pattern ACTION = cue(
            "очистил|перезапустил|переустановил|проверили|повторили|обновили|попробовал");
    private static final Pattern STATE = cue(
            "сбой сохраняется|всё ещё|все еще|исправлено|восстановлен|решен[ао]|на проверке");
    private final LlmProperties properties;

    public OpenAiLlmClient(LlmProperties properties) {
        this.properties = properties;
    }

    @Override
    public LlmResponse generate(LlmRequest request) throws InterruptedException {
        if (properties.emulatorMode() == EmulatorMode.ERROR) {
            throw new LlmFailure(LlmFailure.Kind.TRANSIENT);
        }
        if (properties.emulatorMode() == EmulatorMode.TIMEOUT) {
            Thread.sleep(properties.attemptTimeout().plusSeconds(1).toMillis());
        }
        Set<Integer> ids = new LinkedHashSet<>();
        select(request.ticketFragments(), PROBLEM, false, ids);
        select(request.ticketFragments(), ACTION, true, ids);
        select(request.ticketFragments(), STATE, true, ids);
        return new LlmResponse(List.copyOf(ids));
    }

    private void select(List<String> fragments, Pattern cue, boolean latest, Set<Integer> ids) {
        Integer selected = null;
        for (int i = 0; i < fragments.size(); i++) {
            String fragment = fragments.get(i);
            if (fragment.length() <= MAX_FRAGMENT_LENGTH && cue.matcher(fragment).find()) {
                selected = i + 1;
                if (!latest) {
                    break;
                }
            }
        }
        if (selected != null) {
            ids.add(selected);
        }
    }

    private static Pattern cue(String expression) {
        return Pattern.compile(expression, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }
}
