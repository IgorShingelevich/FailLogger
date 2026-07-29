package com.qa.framework.faillogger;

import java.nio.file.Path;

/**
 * Контракт сохранения бандла падения на диск.
 * Вынесен отдельно, чтобы extension не знал про Jackson/пути/структуру папок.
 */
public interface FailureLogStorageService {

    /**
     * Сохраняет бандл в структуру:
     * {baseDir}/{testRunType.folderName()}/{runTimestamp}_{testClassSimpleName}/
     *     meta.json
     *     pod1.json
     *     pod2.json
     *     pod3.json
     *
     * @return путь к созданной директории — используется потом как attachment
     */
    Path save(TestFailureBundleDto bundle);
}
