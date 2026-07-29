package com.qa.framework.faillogger;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Ровно то, что уходит в {className}_{stage}_meta.json.
 * Раньше в meta.json писался только список failures, и отрезок времени
 * (с какого момента по какой собраны логи) существовал только в оперативной
 * памяти в TestFailureBundleDto — терялся на диске. Теперь окно явное.
 */
public class FailureRunMetaDto {

    private final TestRunType testRunType;
    private final String testClassSimpleName;
    /** Начало окна — момент beforeAll, ДО первого теста класса. */
    private final LocalDateTime windowFrom;
    /** Конец окна — момент afterAll, когда реально дёрнули getLog(). */
    private final LocalDateTime windowTo;
    private final List<RunCtxtDto> failures;

    public FailureRunMetaDto(TestRunType testRunType,
                              String testClassSimpleName,
                              LocalDateTime windowFrom,
                              LocalDateTime windowTo,
                              List<RunCtxtDto> failures) {
        this.testRunType = testRunType;
        this.testClassSimpleName = testClassSimpleName;
        this.windowFrom = windowFrom;
        this.windowTo = windowTo;
        this.failures = failures;
    }

    public TestRunType getTestRunType() {
        return testRunType;
    }

    public String getTestClassSimpleName() {
        return testClassSimpleName;
    }

    public LocalDateTime getWindowFrom() {
        return windowFrom;
    }

    public LocalDateTime getWindowTo() {
        return windowTo;
    }

    public List<RunCtxtDto> getFailures() {
        return failures;
    }
}
