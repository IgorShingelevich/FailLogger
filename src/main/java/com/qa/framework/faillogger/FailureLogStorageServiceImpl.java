package com.qa.framework.faillogger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * ДОПУЩЕНИЕ: корневая директория хранения задаётся системным свойством
 * -Dqa.logs.base.dir=/path/на/защищённом/терминале
 * По умолчанию — "./qa-fail-logs" (для локального прогона из IDEA, как ты и просил:
 * "сохраняем вложенные папки с названием времени прогона и именем тестового класса").
 */
@Service
public class FailureLogStorageServiceImpl implements FailureLogStorageService {

    private static final String BASE_DIR_PROP = "qa.logs.base.dir";
    private static final String DEFAULT_BASE_DIR = "./qa-fail-logs";
    private static final DateTimeFormatter RUN_TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final ObjectMapper objectMapper;

    public FailureLogStorageServiceImpl() {
        this.objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    @Override
    public Path save(TestFailureBundleDto bundle) {
        String baseDirRaw = System.getProperty(BASE_DIR_PROP, DEFAULT_BASE_DIR);

        String className = bundle.getPrimaryFailure().getTestClassSimpleName();
        String stageToken = buildStageToken(bundle.getFailures());

        // имя папки: время_класс_фаза — для быстрой навигации глазами
        String runFolderName = bundle.getCollectedAt().format(RUN_TS_FORMAT)
                + "_" + className + "_" + stageToken;

        Path targetDir = Paths.get(baseDirRaw, bundle.getTestRunType().folderName(), runFolderName);

        // общий префикс файла: класс_фаза — так каждый файл самодостаточен
        // даже если его вытащат из папки отдельно (например, при grep по каталогу)
        String filePrefix = className + "_" + stageToken;

        try {
            Files.createDirectories(targetDir);

            FailureRunMetaDto meta = new FailureRunMetaDto(
                    bundle.getTestRunType(),
                    className,
                    bundle.getClassInitTime(),   // windowFrom — момент beforeAll
                    bundle.getCollectedAt(),      // windowTo — момент afterAll
                    bundle.getFailures());
            writeJson(targetDir.resolve(filePrefix + "_meta.json"), meta);

            for (Map.Entry<String, List<PodLogDto>> entry : bundle.getPodLogsByPodName().entrySet()) {
                String podName = entry.getKey();
                writeJson(targetDir.resolve(filePrefix + "_" + podName + ".json"), entry.getValue());
            }
        } catch (IOException e) {
            // намеренно не глотаем тихо: сбор диагностики не должен маскировать факт падения теста,
            // но и не должен ронять сам тестовый прогон — поэтому unchecked, а не rethrow как есть
            throw new UncheckedIOException("Не удалось сохранить логи падения в " + targetDir, e);
        }

        // регистрируем факт сохранения в общем реестре прогона —
        // из него SuiteFailureSummaryListener соберёт один сводный файл на весь suite
        FailureRunRegistry.register(new FailureRunRegistry.Entry(
                bundle.getTestRunType(), className, stageToken,
                bundle.getClassInitTime(), bundle.getCollectedAt(), targetDir));

        return targetDir;
    }

    /**
     * Если в классе упал только один тест (или несколько, но на одной и той же фазе) —
     * возвращаем эту фазу как есть, например TEST_BODY.
     * Если фазы разные (один тест упал в BEFORE_EACH, другой в теле) — склеиваем
     * через "+", например BEFORE_EACH+TEST_BODY, чтобы не потерять ни одну фазу
     * в имени файла и не соврать, указав только первую попавшуюся.
     */
    private String buildStageToken(List<RunCtxtDto> failures) {
        java.util.LinkedHashSet<String> distinctStages = new java.util.LinkedHashSet<>();
        for (RunCtxtDto failure : failures) {
            distinctStages.add(failure.getStage().name());
        }
        return String.join("+", distinctStages);
    }

    private void writeJson(Path file, Object payload) throws IOException {
        objectMapper.writeValue(file.toFile(), payload);
    }
}
