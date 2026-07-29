package com.qa.framework.faillogger;

import java.time.LocalDateTime;

/**
 * Одна распарсенная строка лога пода.
 *
 * ДОПУЩЕНИЕ: базовые поля (level, timestamp, message, podName) — это то,
 * что "уже заполнено" в твоём parseLog(String). Ниже — четыре поля,
 * которые ты просил добавить сверху:
 *   - testRunType   — из какого прогона пришёл лог (CRIT/ALPHA/ENABLERS/CUSTOM)
 *   - runCtxt        — на чём и где споткнулся тест (стадия/класс/метод)
 *   - errorMessage   — текст перехваченной ошибки (может отличаться от
 *                       текста самой строки лога — это ошибка теста, а не пода)
 *   - testClassSimpleName / testMethodName — дублируются здесь же для
 *                       удобной фильтрации JSON без похода в runCtxt
 *
 * Если у тебя PodLogDto уже существует с другим набором базовых полей —
 * просто добавь в него ниженазванные 4-5 полей, конструктор/сеттеры не принципиальны.
 */
public class PodLogDto {

    // "уже существующие" поля — оставлены как есть по твоему описанию
    private String level;
    private LocalDateTime timestamp;
    private String message;
    private String podName;

    // добавленные поля
    private TestRunType testRunType;
    private RunCtxtDto runCtxt;
    private String errorMessage;
    private String testClassSimpleName;
    private String testMethodName;

    public PodLogDto() {
    }

    public PodLogDto(String level, LocalDateTime timestamp, String message, String podName) {
        this.level = level;
        this.timestamp = timestamp;
        this.message = message;
        this.podName = podName;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getPodName() {
        return podName;
    }

    public void setPodName(String podName) {
        this.podName = podName;
    }

    public TestRunType getTestRunType() {
        return testRunType;
    }

    public void setTestRunType(TestRunType testRunType) {
        this.testRunType = testRunType;
    }

    public RunCtxtDto getRunCtxt() {
        return runCtxt;
    }

    public void setRunCtxt(RunCtxtDto runCtxt) {
        this.runCtxt = runCtxt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getTestClassSimpleName() {
        return testClassSimpleName;
    }

    public void setTestClassSimpleName(String testClassSimpleName) {
        this.testClassSimpleName = testClassSimpleName;
    }

    public String getTestMethodName() {
        return testMethodName;
    }

    public void setTestMethodName(String testMethodName) {
        this.testMethodName = testMethodName;
    }
}
