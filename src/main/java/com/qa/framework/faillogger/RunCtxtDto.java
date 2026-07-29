package com.qa.framework.faillogger;

import java.time.LocalDateTime;

/**
 * Контекст падения: на какой стадии, в каком классе/методе, когда.
 * Иммутабельный, собирается в момент перехвата исключения.
 */
public class RunCtxtDto {

    private final String testClassSimpleName;
    private final String testMethodName;
    private final TestStage stage;
    private final LocalDateTime failedAt;
    private final String errorMessage;

    public RunCtxtDto(String testClassSimpleName,
                       String testMethodName,
                       TestStage stage,
                       LocalDateTime failedAt,
                       String errorMessage) {
        this.testClassSimpleName = testClassSimpleName;
        this.testMethodName = testMethodName;
        this.stage = stage;
        this.failedAt = failedAt;
        this.errorMessage = errorMessage;
    }

    public String getTestClassSimpleName() {
        return testClassSimpleName;
    }

    public String getTestMethodName() {
        return testMethodName;
    }

    public TestStage getStage() {
        return stage;
    }

    public LocalDateTime getFailedAt() {
        return failedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
