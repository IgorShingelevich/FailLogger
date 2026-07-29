package com.qa.framework.faillogger;

/**
 * Достаёт TestRunType из рантайма. ДОПУЩЕНИЕ: приоритет —
 * системное свойство -Dqa.run.type=CRIT|ALPHA|ENABLERS|CUSTOM,
 * иначе переменная окружения QA_RUN_TYPE, иначе CUSTOM по умолчанию
 * (это и есть тот самый "локальный прогон из идеи" без явного контекста CI).
 */
final class TestRunTypeResolver {

    private static final String SYS_PROP = "qa.run.type";
    private static final String ENV_VAR = "QA_RUN_TYPE";

    private TestRunTypeResolver() {
    }

    static TestRunType resolve() {
        String raw = System.getProperty(SYS_PROP);
        if (raw == null || raw.isBlank()) {
            raw = System.getenv(ENV_VAR);
        }
        if (raw == null || raw.isBlank()) {
            return TestRunType.CUSTOM;
        }
        try {
            return TestRunType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            // не падаем из-за опечатки в конфиге — уходим в CUSTOM,
            // чтобы не терять сам факт сбора логов
            return TestRunType.CUSTOM;
        }
    }
}
