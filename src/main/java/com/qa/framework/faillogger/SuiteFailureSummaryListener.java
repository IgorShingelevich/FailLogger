package com.qa.framework.faillogger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestPlan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * В конце ВСЕГО test-run'а (а не одного класса) собирает единый файл
 * run-summary_{timestamp}.json со всеми классами, где были падения:
 * testRunType, класс, фаза(ы), окно логов, путь к папке с логами.
 *
 * Это и есть "добавляются к ошибкам тестового набора" — не нужно идти
 * по каждой отдельной папке класса, чтобы понять общую картину прогона.
 *
 * Регистрация (обязательно, отдельной строкой от LauncherSessionListener):
 * src/test/resources/META-INF/services/org.junit.platform.launcher.TestExecutionListener
 *   com.qa.framework.faillogger.SuiteFailureSummaryListener
 */
public class SuiteFailureSummaryListener implements TestExecutionListener {

    private static final String BASE_DIR_PROP = "qa.logs.base.dir";
    private static final String DEFAULT_BASE_DIR = "./qa-fail-logs";
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .enable(SerializationFeature.INDENT_OUTPUT);

    @Override
    public void testPlanExecutionFinished(TestPlan testPlan) {
        List<FailureRunRegistry.Entry> entries = FailureRunRegistry.snapshotAndClear();
        if (entries.isEmpty()) {
            return; // весь прогон зелёный — сводный файл не нужен
        }

        String baseDirRaw = System.getProperty(BASE_DIR_PROP, DEFAULT_BASE_DIR);
        Path baseDir = Paths.get(baseDirRaw);
        Path summaryFile = baseDir.resolve("run-summary_" + LocalDateTime.now().format(TS_FORMAT) + ".json");

        try {
            Files.createDirectories(baseDir);
            objectMapper.writeValue(summaryFile.toFile(), entries);
            System.out.println("[FailLogger] сводка по упавшим классам за прогон: " + summaryFile.toAbsolutePath()
                    + " (" + entries.size() + " класс(ов) с падениями)");
        } catch (IOException e) {
            System.err.println("[FailLogger] не удалось записать сводку прогона: " + e.getMessage());
        }
    }
}
