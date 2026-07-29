package com.qa.framework.faillogger;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Единица хранения на диске (в attachment / в защищённом каталоге):
 * метаданные падения + логи трёх подов за окно [classInitTime .. afterAllTime].
 */
public class TestFailureBundleDto {

    private final TestRunType testRunType;
    // список, а не одна запись: в классе может упасть несколько @Test,
    // окно сбора логов при этом всё равно одно на класс — [classInitTime..collectedAt]
    private final List<RunCtxtDto> failures;
    private final LocalDateTime classInitTime;
    private final LocalDateTime collectedAt;
    private final Map<String, List<PodLogDto>> podLogsByPodName; // "pod1" -> ..., "pod2" -> ..., "pod3" -> ...

    public TestFailureBundleDto(TestRunType testRunType,
                                 List<RunCtxtDto> failures,
                                 LocalDateTime classInitTime,
                                 LocalDateTime collectedAt,
                                 Map<String, List<PodLogDto>> podLogsByPodName) {
        this.testRunType = testRunType;
        this.failures = failures;
        this.classInitTime = classInitTime;
        this.collectedAt = collectedAt;
        this.podLogsByPodName = podLogsByPodName;
    }

    public TestRunType getTestRunType() {
        return testRunType;
    }

    public List<RunCtxtDto> getFailures() {
        return failures;
    }

    /** Первое зафиксированное падение — удобно для имени папки/для denormalized-поля в PodLogDto. */
    public RunCtxtDto getPrimaryFailure() {
        return failures.isEmpty() ? null : failures.get(0);
    }

    public LocalDateTime getClassInitTime() {
        return classInitTime;
    }

    public LocalDateTime getCollectedAt() {
        return collectedAt;
    }

    public Map<String, List<PodLogDto>> getPodLogsByPodName() {
        return podLogsByPodName;
    }
}
