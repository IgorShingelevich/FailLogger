package com.qa.framework.faillogger;

/**
 * Тип тестового прогона. Определяет, в какую из 4 директорий
 * (critRun / alphaRun / enablerRun / currentRun) уйдут артефакты падения.
 *
 * ДОПУЩЕНИЕ: значение резолвится в рантайме на BeforeAll через
 * системное свойство / переменную окружения (см. TestRunTypeResolver).
 * Если у тебя это приходит иначе (например, из тега @Tag, из CI-параметра
 * пайплайна или из имени Jenkins job) — подмени реализацию резолвера,
 * сам enum и остальной код от этого не зависят.
 */
public enum TestRunType {
    CRIT("critRun"),
    ALPHA("alphaRun"),
    ENABLERS("enablerRun"),
    CUSTOM("currentRun");

    private final String folderName;

    TestRunType(String folderName) {
        this.folderName = folderName;
    }

    public String folderName() {
        return folderName;
    }
}
