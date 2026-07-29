package com.qa.framework.faillogger;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Comparator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.stream.Stream;

/**
 * Чистит {@code qa.logs.base.dir} от директорий падений старше N дней.
 *
 * Почему LauncherSessionListener, а не что-то внутри FailLoggerExtension:
 * FailLoggerExtension создаётся JUnit на каждый тестовый класс, и если
 * чистить в beforeAll() — при параллельном запуске нескольких классов
 * чистка будет дёргаться многократно и гоняться за файлами, которые
 * параллельно же пишет соседний класс. LauncherSessionListener,
 * зарегистрированный через ServiceLoader, гарантированно срабатывает
 * ОДИН раз в самом начале всего test-run'а, до старта первого теста —
 * это тот же принцип, что у Ryuk в Testcontainers: убрать за прошлым
 * прогоном, не мешая текущему.
 *
 * Регистрация (обязательно):
 * src/test/resources/META-INF/services/org.junit.platform.launcher.LauncherSessionListener
 *   com.qa.framework.faillogger.FailureLogRetentionCleaner
 *
 * Также нужно включить discovery в JUnit Platform (обычно уже включено):
 * -Djunit.platform.launcher.interceptors.enabled=true не требуется,
 * ServiceLoader для LauncherSessionListener работает "из коробки" начиная с JUnit 5.7.
 */
public class FailureLogRetentionCleaner implements LauncherSessionListener {

    private static final String BASE_DIR_PROP = "qa.logs.base.dir";
    private static final String DEFAULT_BASE_DIR = "./qa-fail-logs";
    private static final String RETENTION_DAYS_PROP = "qa.logs.retention.days";
    private static final int DEFAULT_RETENTION_DAYS = 20;

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        Path baseDir = Paths.get(System.getProperty(BASE_DIR_PROP, DEFAULT_BASE_DIR));
        int retentionDays = Integer.getInteger(RETENTION_DAYS_PROP, DEFAULT_RETENTION_DAYS);

        if (!Files.exists(baseDir)) {
            return;
        }

        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);

        // структура: baseDir/{critRun|alphaRun|enablerRun|currentRun}/{timestamp_className}/*.json
        for (TestRunType type : TestRunType.values()) {
            Path typeDir = baseDir.resolve(type.folderName());
            if (!Files.isDirectory(typeDir)) {
                continue;
            }
            try (Stream<Path> runDirs = Files.list(typeDir)) {
                runDirs.filter(Files::isDirectory)
                        .filter(dir -> isOlderThan(dir, cutoff))
                        .forEach(this::deleteRecursively);
            } catch (IOException e) {
                throw new UncheckedIOException("Не удалось прочитать " + typeDir + " для чистки старых логов", e);
            }
        }
    }

    private boolean isOlderThan(Path dir, Instant cutoff) {
        try {
            Instant lastModified = Files.getLastModifiedTime(dir).toInstant();
            return lastModified.isBefore(cutoff);
        } catch (IOException e) {
            // если не смогли прочитать метаданные — лучше не трогать директорию
            return false;
        }
    }

    private void deleteRecursively(Path dir) {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.delete(path);
                } catch (IOException e) {
                    System.err.println("[FailLogger] не удалось удалить " + path + ": " + e.getMessage());
                }
            });
            System.out.println("[FailLogger] удалена устаревшая директория логов: " + dir);
        } catch (IOException e) {
            System.err.println("[FailLogger] не удалось обойти " + dir + " для удаления: " + e.getMessage());
        }
    }
}
