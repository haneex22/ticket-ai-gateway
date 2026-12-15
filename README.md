# Резюме тикетов службы поддержки — лабораторная № 1, вариант 8

Учебный Spring Boot-сервис выделяет из вымышленного тикета проблему, уже выполненные действия и текущее состояние, если такие сведения присутствуют. Итоговое резюме собирается из предложений исходного текста. Для запуска нужны Java 17 и Maven 3.9. Сервис работает локально и использует эмуляцию провайдера.

## Запуск в PowerShell

```powershell
mvn test
mvn spring-boot:run
```

В другом терминале из корня проекта:

```powershell
curl.exe -sS -H 'Content-Type: application/json' --data-binary '@examples/ticket.json' http://127.0.0.1:8080/api/v1/tickets/summary
```

Пример возвращает `READY` и фрагменты 2, 4 и 6. В них описаны ошибка 504, действия пользователя и состояние на момент последней проверки.

Для демонстрации резерва остановите процесс, задайте режим `TIMEOUT` и повторите запрос после перезапуска:

```powershell
$env:LLM_EMULATOR_MODE = 'TIMEOUT'
mvn spring-boot:run
# После остановки процесса.
Remove-Item Env:LLM_EMULATOR_MODE
```

Ответ содержит `NEEDS_REVIEW` и пустое резюме. В журнале будут две попытки `openai-emulated/TIMEOUT` и одна `internal/OK`. Для демонстрации временной ошибки используйте `ERROR`. Чтобы поменять провайдеров местами, перед запуском задайте `LLM_ACTIVE_PROVIDER=internal` и `LLM_FALLBACK_PROVIDER=openai-emulated`. Тогда заглушка как основной провайдер вернёт `INSUFFICIENT_SIGNAL`.

Количество попыток и сумма их длительностей доступны через локальный JMX, MBean `ru.ncfu.lab.ticket:type=GatewayMetrics`, операция `snapshot()`. Полный контракт и правила для ассистента в [README-AI.md](README-AI.md). Промпты, ответы и прототип в [experiment.md](experiment.md).
