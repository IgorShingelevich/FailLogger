package com.qa.framework.faillogger;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.openshift.client.OpenShiftClient;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.LifecycleMethodExecutionExceptionHandler;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Реализует контракт @FailLogger.
 *
 * Почему сразу два "обработчика ошибок" (TestExecutionExceptionHandler +
 * LifecycleMethodExecutionExceptionHandler), а не один TestWatcher:
 * TestWatcher.testFailed() узнаёт о падении ПОСЛЕ того, как JUnit уже
 * определил итог теста, но НЕ говорит, на какой фазе (BeforeEach/тело/
 * AfterEach) оно случилось. Чтобы честно заполнить RunCtxtDto.stage,
 * перехватываем исключение на месте: TestExecutionExceptionHandler — тело
 * теста, LifecycleMethodExecutionExceptionHandler — beforeAll/beforeEach/
 * afterEach/afterAll. Оба обязаны прокинуть исключение дальше (rethrow),
 * иначе JUnit решит, что тест прошёл.
 *
 * Тяжёлая работа (getLog с трёх подов) сознательно НЕ делается в момент
 * падения — только фиксируем факт+контекст. Сам сбор — в afterAll(),
 * как ты и просил, одним проходом по всем трём подам за всё время жизни класса.
 */
public class FailLoggerExtension implements
        BeforeAllCallback,
        AfterAllCallback,
        TestExecutionExceptionHandler,
        LifecycleMethodExecutionExceptionHandler {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(FailLoggerExtension.class);

    private static final String KEY_CLASS_INIT_TIME = "classInitTime";
    private static final String KEY_TEST_RUN_TYPE = "testRunType";
    private static final String KEY_PODS = "pods";
    private static final String KEY_NAMESPACE = "namespace";
    private static final String KEY_FAILURES = "failures";

    // ---------- BeforeAll: фиксируем точку отсчёта окна сбора логов ----------

    @Override
    public void beforeAll(ExtensionContext context) {
        ExtensionContext.Store store = context.getStore(NAMESPACE);

        store.put(KEY_CLASS_INIT_TIME, LocalDateTime.now());
        store.put(KEY_TEST_RUN_TYPE, TestRunTypeResolver.resolve());
        store.put(KEY_FAILURES, new ArrayList<RunCtxtDto>());

        FailLogger annotation = context.getRequiredTestClass().getAnnotation(FailLogger.class);
        store.put(KEY_NAMESPACE, resolveNamespace(annotation, context));
        store.put(KEY_PODS, resolvePods(annotation, context));
    }

    // ---------- Падение в теле теста ----------

    @Override
    public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        recordFailure(context, TestStage.TEST_BODY, throwable);
        throw throwable; // не глотаем — тест обязан остаться красным
    }

    // ---------- Падения в lifecycle-методах ----------

    @Override
    public void handleBeforeAllMethodExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        recordFailure(context, TestStage.BEFORE_ALL, throwable);
        throw throwable;
    }

    @Override
    public void handleBeforeEachMethodExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        recordFailure(context, TestStage.BEFORE_EACH, throwable);
        throw throwable;
    }

    @Override
    public void handleAfterEachMethodExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        recordFailure(context, TestStage.AFTER_EACH, throwable);
        throw throwable;
    }

    @Override
    public void handleAfterAllMethodExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        recordFailure(context, TestStage.AFTER_ALL, throwable);
        throw throwable;
    }

    private void recordFailure(ExtensionContext context, TestStage stage, Throwable throwable) {
        // достаём общий на класс список failures через class-level store:
        ExtensionContext.Store classStore = classStore(context);

        @SuppressWarnings("unchecked")
        List<RunCtxtDto> failures = (List<RunCtxtDto>) classStore.get(KEY_FAILURES);
        if (failures == null) {
            failures = new ArrayList<>();
        }

        String className = context.getRequiredTestClass().getSimpleName();
        String methodName = context.getTestMethod().map(m -> m.getName()).orElse("<class-level>");
        String errorMessage = throwable.getClass().getSimpleName()
                + (throwable.getMessage() != null ? ": " + throwable.getMessage() : "");

        failures.add(new RunCtxtDto(className, methodName, stage, LocalDateTime.now(), errorMessage));
        classStore.put(KEY_FAILURES, failures);
    }

    // ---------- AfterAll: если были падения — собираем логи и сохраняем ----------

    @Override
    public void afterAll(ExtensionContext context) {
        ExtensionContext.Store store = classStore(context);

        @SuppressWarnings("unchecked")
        List<RunCtxtDto> failures = (List<RunCtxtDto>) store.get(KEY_FAILURES);
        if (failures == null || failures.isEmpty()) {
            return; // класс отработал чисто — логи не собираем
        }

        LocalDateTime classInitTime = (LocalDateTime) store.get(KEY_CLASS_INIT_TIME);
        TestRunType testRunType = (TestRunType) store.get(KEY_TEST_RUN_TYPE);
        @SuppressWarnings("unchecked")
        List<Pod> pods = (List<Pod>) store.get(KEY_PODS);

        OpenShiftLogService logService = springBean(context, OpenShiftLogService.class);
        FailureLogStorageService storageService = springBean(context, FailureLogStorageService.class);

        Map<String, List<PodLogDto>> podLogsByPodName = new LinkedHashMap<>();
        LocalDateTime collectedAt = LocalDateTime.now();

        for (Pod pod : pods) {
            String podName = pod.getMetadata().getName();
            String rawLog = logService.getRawLog(pod, classInitTime);
            List<PodLogDto> parsed = logService.parseLog(rawLog, podName);

            // денормализуем на каждую строку — это тот самый "историзм по сущностям"
            RunCtxtDto primaryFailure = failures.get(0);
            for (PodLogDto dto : parsed) {
                dto.setTestRunType(testRunType);
                dto.setRunCtxt(primaryFailure);
                dto.setErrorMessage(primaryFailure.getErrorMessage());
                dto.setTestClassSimpleName(primaryFailure.getTestClassSimpleName());
                dto.setTestMethodName(primaryFailure.getTestMethodName());
            }
            podLogsByPodName.put(podName, parsed);
        }

        TestFailureBundleDto bundle = new TestFailureBundleDto(
                testRunType, failures, classInitTime, collectedAt, podLogsByPodName);

        Path savedDir = storageService.save(bundle);

        attachToReport(context, savedDir);
    }

    // ---------- вспомогательное ----------

    /**
     * Store, общий для всего класса (а не для конкретного теста):
     * context в beforeAll — уже container-level, поэтому его Store и есть
     * "class store"; из handleXxxException(context) для method-level
     * контекстов поднимаемся к родителю, чтобы попасть в тот же namespace/store.
     */
    private ExtensionContext.Store classStore(ExtensionContext context) {
        ExtensionContext classLevelContext = context;
        while (classLevelContext.getTestMethod().isPresent() && classLevelContext.getParent().isPresent()) {
            classLevelContext = classLevelContext.getParent().get();
        }
        return classLevelContext.getStore(NAMESPACE);
    }

    private String resolveNamespace(FailLogger annotation, ExtensionContext context) {
        if (annotation != null && !annotation.namespace().isBlank()) {
            return annotation.namespace();
        }
        // ДОПУЩЕНИЕ: если namespace не задан в аннотации — берём из системного свойства.
        // Заменить на актуальный источник (application.yml / ConfigMap) при интеграции.
        return System.getProperty("qa.openshift.namespace", "default");
    }

    private List<Pod> resolvePods(FailLogger annotation, ExtensionContext context) {
        OpenShiftClient client = springBean(context, OpenShiftClient.class);
        String namespace = (String) classStore(context).get(KEY_NAMESPACE);
        String[] podNames = annotation != null ? annotation.podNames() : new String[]{"pod1", "pod2", "pod3"};

        List<Pod> pods = new ArrayList<>();
        for (String podName : podNames) {
            Pod pod = client.pods().inNamespace(namespace).withName(podName).get();
            if (pod != null) {
                pods.add(pod);
            }
            // если под не найден (например, ещё не поднялся) — молча пропускаем,
            // это не должно ронять beforeAll теста
        }
        return pods;
    }

    private <T> T springBean(ExtensionContext context, Class<T> type) {
        return SpringExtension.getApplicationContext(context).getBean(type);
    }

    /**
     * Собираем 4 json-а (meta + 3 пода) в zip и кладём во вложение Allure.
     * ДОПУЩЕНИЕ: используется allure-java-commons — если в проекте другой
     * репортер (ReportPortal, встроенный surefire-report), меняется только
     * этот метод, остальной extension от репортера не зависит.
     */
    private void attachToReport(ExtensionContext context, Path savedDir) {
        try {
            byte[] zipBytes = zipDirectory(savedDir);
            String attachmentName = "pod-logs_" + savedDir.getFileName();
            io.qameta.allure.Allure.addAttachment(attachmentName, "application/zip",
                    new java.io.ByteArrayInputStream(zipBytes), "zip");
        } catch (Exception e) {
            // аттач в отчёт — best-effort: файлы уже лежат на диске через storageService.save(),
            // потеря именно attachment-а не должна маскировать факт падения теста
            System.err.println("[FailLogger] не удалось приложить логи к Allure: " + e.getMessage());
        }
    }

    private byte[] zipDirectory(Path dir) throws java.io.IOException {
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        try (java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(baos)) {
            try (java.util.stream.Stream<Path> files = java.nio.file.Files.list(dir)) {
                for (Path file : (Iterable<Path>) files::iterator) {
                    if (java.nio.file.Files.isRegularFile(file)) {
                        zos.putNextEntry(new java.util.zip.ZipEntry(file.getFileName().toString()));
                        java.nio.file.Files.copy(file, zos);
                        zos.closeEntry();
                    }
                }
            }
        }
        return baos.toByteArray();
    }
}
