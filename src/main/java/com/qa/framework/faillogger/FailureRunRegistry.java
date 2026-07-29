package com.qa.framework.faillogger;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Статический in-memory реестр: каждый раз, когда FailureLogStorageServiceImpl
 * реально сохраняет бандл на диск (то есть был failure), сюда добавляется запись.
 * SuiteFailureSummaryListener в конце всего test-run'а сериализует этот список
 * в один сводный файл — "ошибки тестового набора" одним взглядом, без похода
 * по каждой отдельной папке класса.
 *
 * Статик — намеренно: TestExecutionListener и extension живут в разных точках
 * жизненного цикла JUnit Platform и не имеют общего DI-контекста, которым можно
 * было бы это прокинуть иначе. Регистр живёт в рамках одного JVM-процесса —
 * ровно на один test-run, что нам и нужно.
 */
final class FailureRunRegistry {

    private static final List<Entry> ENTRIES = new CopyOnWriteArrayList<>();

    private FailureRunRegistry() {
    }

    static void register(Entry entry) {
        ENTRIES.add(entry);
    }

    static List<Entry> snapshotAndClear() {
        List<Entry> copy = List.copyOf(ENTRIES);
        ENTRIES.clear();
        return copy;
    }

    static final class Entry {
        final TestRunType testRunType;
        final String testClassSimpleName;
        final String stageToken;
        final LocalDateTime windowFrom;
        final LocalDateTime windowTo;
        final Path savedDir;

        Entry(TestRunType testRunType, String testClassSimpleName, String stageToken,
              LocalDateTime windowFrom, LocalDateTime windowTo, Path savedDir) {
            this.testRunType = testRunType;
            this.testClassSimpleName = testClassSimpleName;
            this.stageToken = stageToken;
            this.windowFrom = windowFrom;
            this.windowTo = windowTo;
            this.savedDir = savedDir;
        }

        // геттеры нужны Jackson-у для сериализации в сводный json
        public TestRunType getTestRunType() {
            return testRunType;
        }

        public String getTestClassSimpleName() {
            return testClassSimpleName;
        }

        public String getStageToken() {
            return stageToken;
        }

        public LocalDateTime getWindowFrom() {
            return windowFrom;
        }

        public LocalDateTime getWindowTo() {
            return windowTo;
        }

        public String getSavedDir() {
            return savedDir.toAbsolutePath().toString();
        }
    }
}
